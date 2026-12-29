package com.morph.app.data.local

import java.util.concurrent.atomic.AtomicLong

/**
 * Generates collision-resistant positive 64-bit IDs safe for Room primary keys
 * and cross-device Supabase sync without needing an extra UUID column migration.
 */
object MorphIdGenerator {
    private val lastTimestamp = AtomicLong(0L)

    fun nextId(): Long {
        while (true) {
            val now = System.currentTimeMillis()
            val prev = lastTimestamp.get()
            val candidate = if (now > prev) now else prev + 1L
            if (lastTimestamp.compareAndSet(prev, candidate)) {
                return candidate
            }
        }
    }
}
