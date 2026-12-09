package rip.ysm.compat.carryon;

import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** 追踪手部和回退路径借用的 Carry On 展示缓存，由客户端 tick 和断线事件释放。 */
final class CarryOnDisplayCache<K> {
    private record Content(@Nullable CompoundTag tag) {}

    private final Map<K, Content> used = new IdentityHashMap<>();
    private final Consumer<K> evict;

    CarryOnDisplayCache(Consumer<K> evict) {
        this.evict = evict;
    }

    void track(K owner, @Nullable CompoundTag content) {
        invalidateIfChanged(owner, content);
        used.computeIfAbsent(owner, ignored -> new Content(content == null ? null : content.copy()));
    }

    void invalidateIfChanged(K owner, @Nullable CompoundTag content) {
        Content cached = used.get(owner);
        if (cached != null && !Objects.equals(cached.tag(), content)) invalidate(owner);
    }

    void invalidate(K owner) {
        if (used.remove(owner) != null) evict.accept(owner);
    }

    void invalidateMatching(Predicate<K> predicate) {
        var iterator = used.keySet().iterator();
        while (iterator.hasNext()) {
            K owner = iterator.next();
            if (!predicate.test(owner)) continue;
            iterator.remove();
            evict.accept(owner);
        }
    }

    void clear() {
        invalidateMatching(owner -> true);
    }
}
