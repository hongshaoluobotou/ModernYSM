package rip.ysm.compat.carryon;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CarryOnDisplayCacheTest {
    @Test
    void keepsUnchangedContentAndEvictsWhenTheContentChanges() {
        var evicted = new ArrayList<Object>();
        var cache = new CarryOnDisplayCache<Object>(evicted::add);
        var owner = new Object();
        var content = new CompoundTag();
        content.putString("id", "minecraft:cow");
        cache.track(owner, content);
        cache.invalidateIfChanged(owner, content.copy());
        assertEquals(List.of(), evicted);

        content.putString("id", "minecraft:pig");
        cache.track(owner, content);
        assertEquals(List.of(owner), evicted);
        cache.invalidateIfChanged(owner, content);
        assertEquals(List.of(owner), evicted);
    }

    @Test
    void dropRemovalAndDisconnectEvictOnlyTrackedOwnersOnce() {
        var evicted = new ArrayList<Object>();
        var cache = new CarryOnDisplayCache<Object>(evicted::add);
        var dropped = new Object();
        var removed = new Object();
        var disconnected = new Object();
        cache.track(dropped, null);
        cache.track(removed, null);
        cache.track(disconnected, null);
        cache.invalidate(new Object());
        cache.invalidate(dropped);
        cache.invalidateMatching(owner -> owner == removed);
        cache.clear();
        cache.clear();
        assertEquals(List.of(dropped, removed, disconnected), evicted);
    }
}
