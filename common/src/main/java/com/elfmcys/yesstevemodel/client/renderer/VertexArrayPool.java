package com.elfmcys.yesstevemodel.client.renderer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.TreeMap;

/** 渲染线程专用的容量分档池；预算仅限制空闲缓存，不限制实际绘制量。 */
final class VertexArrayPool {
    static final int FLOATS = 8, INTS = 3;
    static final int BYTES_PER_VERTEX = (FLOATS + INTS) * Integer.BYTES;
    private final long budget;
    private final int maxCapacity;
    private final TreeMap<Integer, ArrayDeque<ArraysPair>> free = new TreeMap<>();
    private long retainedBytes;
    private long generation;

    VertexArrayPool(long budget, int maxCapacity) {
        this.budget = budget;
        this.maxCapacity = maxCapacity;
    }

    static final class ArraysPair {
        float[] floats;
        int[] ints;

        ArraysPair(int capacity) {
            floats = new float[capacity * FLOATS];
            ints = new int[capacity * INTS];
        }

        int capacity() { return ints.length / INTS; }

        void ensureCapacity(int required) {
            if (required <= capacity()) return;
            int capacity = capacityFor(required);
            floats = Arrays.copyOf(floats, capacity * FLOATS);
            ints = Arrays.copyOf(ints, capacity * INTS);
        }
    }

    static int capacityFor(int required) {
        if (required <= 1024) return 1024;
        if (required > Integer.MAX_VALUE / FLOATS) throw new OutOfMemoryError("YSM vertex array capacity");
        int rounded = Integer.highestOneBit(required - 1) << 1;
        return rounded > Integer.MAX_VALUE / FLOATS ? required : rounded;
    }

    private ArraysPair borrow(int required) {
        int capacity = capacityFor(required);
        var entry = free.ceilingEntry(capacity);
        // 不让很小的批次占掉大模型的缓存。
        if (entry == null || entry.getKey() > (long) capacity * 2) return new ArraysPair(capacity);
        ArraysPair result = entry.getValue().removeFirst();
        if (entry.getValue().isEmpty()) free.remove(entry.getKey());
        retainedBytes -= (long) result.capacity() * BYTES_PER_VERTEX;
        return result;
    }

    private void release(ArraysPair pair) {
        int capacity = pair.capacity();
        long bytes = (long) capacity * BYTES_PER_VERTEX;
        if (capacity > maxCapacity || bytes > budget) return;
        // 场景切换后，旧的小档不能永久占满预算；优先保留刚使用的批次。
        while (bytes > budget - retainedBytes) {
            var entry = free.firstEntry();
            entry.getValue().removeFirst();
            retainedBytes -= (long) entry.getKey() * BYTES_PER_VERTEX;
            if (entry.getValue().isEmpty()) free.remove(entry.getKey());
        }
        free.computeIfAbsent(capacity, ignored -> new ArrayDeque<>()).addLast(pair);
        retainedBytes += bytes;
    }

    Scope open() { return new Scope(); }

    final class Scope {
        private final long epoch = generation;
        private final ArrayList<ArraysPair> borrowed = new ArrayList<>();
        private boolean closed;

        boolean isFrom(VertexArrayPool pool) { return VertexArrayPool.this == pool; }

        ArraysPair borrowArrays(int required) {
            if (closed) throw new IllegalStateException("Closed vertex array scope");
            ArraysPair pair = borrow(required);
            borrowed.add(pair);
            return pair;
        }

        void finish(boolean consumed) {
            if (closed) return;
            closed = true;
            if (consumed && epoch == generation) {
                for (ArraysPair pair : borrowed) release(pair);
            }
            borrowed.clear();
        }
    }

    long retainedBytes() { return retainedBytes; }

    void clear() {
        free.clear();
        retainedBytes = 0;
        generation++;
    }
}
