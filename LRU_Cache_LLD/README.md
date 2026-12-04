# LRU Cache — Low-Level Design (LLD)

A beginner-friendly Java implementation of an **LRU (Least Recently Used) Cache**.

## What it does
- Stores key-value pairs up to a fixed capacity.
- `get(key)` returns the value and marks the key as recently used.
- `put(key, value)` inserts or updates a value and marks it as recently used.
- When full, it removes the least recently used entry.

## Design
The cache combines:
1. **HashMap** — finds a node in average O(1) time.
2. **Doubly linked list** — moves entries to the most-recently-used end and removes the least-recently-used entry in O(1).

The head's next node is the most recently used. The tail's previous node is the least recently used.

## Complexity
| Operation | Average time |
|---|---:|
| get | O(1) |
| put | O(1) |
| remove least recently used | O(1) |

Space: O(capacity).

## Run
Requires JDK 17+ and Maven.

```bash
mvn test
mvn package
java -cp target/classes com.example.lru.Main
```

On Windows PowerShell, use `mvn` if Maven is installed, or run the Maven wrapper if you add one.

## Example
Capacity = 2
- put(1, 10)
- put(2, 20)
- get(1) -> 10 (key 1 becomes most recently used)
- put(3, 30) -> key 2 is evicted
- get(2) -> -1
