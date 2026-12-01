package com.bgsoftware.superiorskyblock.core;

import java.util.Optional;

public abstract class LazyReference<E> {

    // Read and created from several threads: two threads creating it at once each kept their own instance, and what one
    // of them stored was lost.
    private volatile E instance;

    public E get() {
        E value = this.instance;
        if (value == null) {
            synchronized (this) {
                value = this.instance;
                if (value == null)
                    this.instance = value = create();
            }
        }
        return value;
    }

    protected abstract E create();

    public Optional<E> getIfPresent() {
        return Optional.ofNullable(this.instance);
    }

}
