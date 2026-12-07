package com.elfmcys.yesstevemodel.client.renderer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VertexArrayPoolTest {
    @Test
    void nestedScopesDoNotAliasLiveArrays() {
        var pool = new VertexArrayPool(8L << 20, 32_768);
        var outer = pool.open();
        var first = outer.borrowArrays(15_000);
        first.floats[0] = 42;
        var inner = pool.open();
        var second = inner.borrowArrays(15_000);
        assertNotSame(first, second);
        inner.finish(true);
        assertSame(second, outer.borrowArrays(15_000));
        assertEquals(42f, first.floats[0]);
        outer.finish(true);
        assertEquals(2L * 16384 * 44, pool.retainedBytes());
    }

    @Test
    void capacityGrowthPreservesDataAndBudgetNeverLimitsDrawing() {
        var pool = new VertexArrayPool(1024L * 44, 32_768);
        var scope = pool.open();
        var small = scope.borrowArrays(1);
        var large = scope.borrowArrays(1);
        large.ints[0] = 123;
        large.ensureCapacity(40_000);
        assertEquals(123, large.ints[0]);
        assertEquals(65_536, large.capacity());
        scope.finish(true);
        assertEquals(1024L * 44, pool.retainedBytes());
        assertSame(small, pool.open().borrowArrays(1));
    }

    @Test
    void failedOrInvalidatedScopesNeverRecycle() {
        var pool = new VertexArrayPool(8L << 20, 32_768);
        var scope = pool.open();
        var first = scope.borrowArrays(1024);
        scope.finish(false);
        assertEquals(0, pool.retainedBytes());
        var next = pool.open();
        assertNotSame(first, next.borrowArrays(1024));
        pool.clear();
        next.finish(true);
        assertEquals(0, pool.retainedBytes());
    }

    @Test
    void smallRequestsDoNotConsumeHugeArraysAndNewSizesCanReplaceOldOnes() {
        var pool = new VertexArrayPool(16_384L * 44, 32_768);
        var first = pool.open();
        var large = first.borrowArrays(16_000);
        first.finish(true);
        var second = pool.open();
        var small = second.borrowArrays(1);
        assertNotSame(large, small);
        assertEquals(1024, small.capacity());
        second.finish(true);
        assertEquals(1024L * 44, pool.retainedBytes());
        var third = pool.open();
        third.borrowArrays(16_000);
        third.finish(true);
        assertEquals(16_384L * 44, pool.retainedBytes());
    }
}
