package com.example.lru;

public class Main {
    public static void main(String[] args) {
        LRUCache cache = new LRUCache(2);

        cache.put(1, 10);
        cache.put(2, 20);
        System.out.println("After put(1,10), put(2,20): " + cache.getUsageOrder());

        System.out.println("get(1) = " + cache.get(1));
        System.out.println("After get(1): " + cache.getUsageOrder());

        cache.put(3, 30);
        System.out.println("After put(3,30): " + cache.getUsageOrder());
        System.out.println("get(2) = " + cache.get(2) + " (2 was evicted)");
        System.out.println("get(3) = " + cache.get(3));
    }
}
