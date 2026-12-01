package com.bgsoftware.superiorskyblock.core;

import java.util.LinkedList;
import java.util.Queue;

public class ObjectsPool<T extends ObjectsPool.Releasable> {

    private static final int THREAD_CACHE_SIZE = 64;

    private final Queue<T> backend = new LinkedList<>();
    private final Creator<T> creator;
    // Region threads obtain and release pooled objects thousands of times per second: each thread first uses its own
    // free list, the shared queue (one lock) only takes what does not fit.
    private final ThreadLocal<java.util.ArrayDeque<T>> threadCache = ThreadLocal.withInitial(java.util.ArrayDeque::new);

    public ObjectsPool(Creator<T> creator) {
        this(creator, 0);
    }

    public ObjectsPool(Creator<T> creator, int initialCapacity) {
        this.creator = creator;
        for (int i = 0; i < initialCapacity; ++i)
            this.backend.offer(creator.create());
    }

    public T obtain() {
        T obj = this.threadCache.get().poll();
        if (obj != null)
            return obj;
        synchronized (this) {
            obj = this.backend.poll();
        }
        return obj == null ? this.creator.create() : obj;
    }

    public void release(T obj) {
        java.util.ArrayDeque<T> cache = this.threadCache.get();
        if (cache.size() < THREAD_CACHE_SIZE) {
            cache.offer(obj);
            return;
        }
        synchronized (this) {
            this.backend.offer(obj);
        }
    }

    public interface Creator<T> {

        T create();

    }

    public interface Releasable {

        void release();

    }

}
