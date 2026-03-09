package org.example.util;

import java.util.Deque;
import java.util.LinkedList;
import java.util.function.Supplier;

public class ObjectPool<T> {
    private final Deque<T> pool = new LinkedList<>();
    private final Supplier<T> creator;

    public ObjectPool(Supplier<T> creator) {
        this.creator = creator;
    }

    public T obtain() {
        return pool.isEmpty() ? creator.get() : pool.pop();
    }

    public void release(T obj) {
        pool.push(obj);
    }
}
