package corundum.rubinated_nether.utils;

import net.minecraft.Util;

import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

final class BoundedCache<K, V> {
    private static final class Slot<V> {
        final V value;
        volatile long used;

        Slot(V value, long used) {
            this.value = value;
            this.used = used;
        }
    }

    private final ConcurrentHashMap<K, Slot<V>> map = new ConcurrentHashMap<>();
    private final int max;
    private long clock;
    private final AtomicBoolean trimming = new AtomicBoolean();

    BoundedCache(int max) {
        this.max = max;
    }

    V get(K key) {
        Slot<V> slot = map.get(key);
        if (slot == null) {
            return null;
        }
        slot.used = ++clock;
        return slot.value;
    }

    void put(K key, V value) {
        map.put(key, new Slot<>(value, ++clock));
        // Trim on a worker so the thread that overflowed the cache (often the render or client tick thread) never pays for it.
        int size = map.size();
        if (size > max * 2) {
            // Backstop: the worker has fallen behind, so bound the cache here instead of letting it grow.
            trim();
        } else if (size > max && trimming.compareAndSet(false, true)) {
            Util.backgroundExecutor().execute(() -> {
                try {
                    trim();
                } finally {
                    trimming.set(false);
                }
            });
        }
    }

    int size() {
        return map.size();
    }

    void clear() {
        map.clear();
    }

    private synchronized void trim() {
        int excess = map.size() - (max - max / 4);
        if (excess <= 0) {
            return;
        }
        // Find the age cutoff with a primitive sort instead of sorting every entry with a comparator.
        long[] stamps = new long[map.size()];
        int n = 0;
        for (Slot<V> slot : map.values()) {
            if (n == stamps.length) {
                break;
            }
            stamps[n++] = slot.used;
        }
        if (n == 0) {
            return;
        }
        Arrays.sort(stamps, 0, n);
        long cutoff = stamps[Math.min(excess, n) - 1];
        int removed = 0;
        for (Iterator<Map.Entry<K, Slot<V>>> it = map.entrySet().iterator(); it.hasNext() && removed < excess;) {
            Map.Entry<K, Slot<V>> entry = it.next();
            if (entry.getValue().used <= cutoff && map.remove(entry.getKey(), entry.getValue())) {
                removed++;
            }
        }
    }
}
