package com.example.lru;

import java.util.HashMap;
import java.util.Map;

/**
 * LRU cache with O(1) average get and put operations.
 * Not thread-safe.
 */
public class LRUCache {
    private static class Node {
        int key;
        int value;
        Node prev;
        Node next;

        Node(int key, int value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<Integer, Node> cache;
    private final Node head; // sentinel: most-recently-used side
    private final Node tail; // sentinel: least-recently-used side

    public LRUCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than 0");
        }
        this.capacity = capacity;
        this.cache = new HashMap<>();
        this.head = new Node(0, 0);
        this.tail = new Node(0, 0);
        head.next = tail;
        tail.prev = head;
    }

    public int get(int key) {
        Node node = cache.get(key);
        if (node == null) {
            return -1;
        }
        moveToMostRecentlyUsed(node);
        return node.value;
    }

    public void put(int key, int value) {
        Node existing = cache.get(key);
        if (existing != null) {
            existing.value = value;
            moveToMostRecentlyUsed(existing);
            return;
        }

        Node node = new Node(key, value);
        cache.put(key, node);
        addAfterHead(node);

        if (cache.size() > capacity) {
            Node leastRecentlyUsed = removeBeforeTail();
            cache.remove(leastRecentlyUsed.key);
        }
    }

    private void moveToMostRecentlyUsed(Node node) {
        removeNode(node);
        addAfterHead(node);
    }

    private void addAfterHead(Node node) {
        node.prev = head;
        node.next = head.next;
        head.next.prev = node;
        head.next = node;
    }

    private void removeNode(Node node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    private Node removeBeforeTail() {
        Node node = tail.prev;
        removeNode(node);
        return node;
    }

    /** Returns keys from most recently used to least recently used. */
    public String getUsageOrder() {
        StringBuilder result = new StringBuilder("[");
        Node current = head.next;
        while (current != tail) {
            if (result.length() > 1) result.append(", ");
            result.append(current.key);
            current = current.next;
        }
        return result.append("]").toString();
    }

    public int size() {
        return cache.size();
    }
}
