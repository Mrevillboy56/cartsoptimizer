package com.cartsoptimizer;

// Plain counters for the debug line. Client thread only, so no synchronisation.
public final class Stats {

    public int cleanups; // dead carts cleared before the server's remove packet arrived
}
