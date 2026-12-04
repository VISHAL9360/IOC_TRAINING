package com.example.lru;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LRUCacheTest {
    @Test
    void evictsLeastRecentlyUsedEntry() {
        LRUCache cache = new LRUCache(2);
        cache.put(1, 10);
        cache.put(2, 20);
        assertEquals(10, cache.get(1));
        cache.put(3, 30);
        assertEquals(-1, cache.get(2));
        assertEquals(10, cache.get(1));
        assertEquals(30, cache.get(3));
    }

    @Test
    void updatingExistingKeyDoesNotIncreaseSize() {
        LRUCache cache = new LRUCache(2);
        cache.put(1, 10);
        cache.put(1, 99);
        assertEquals(1, cache.size());
        assertEquals(99, cache.get(1));
    }

    @Test
    void rejectsZeroCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new LRUCache(0));
    }
}
