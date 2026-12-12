package corundum.rubinated_nether.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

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
        if (map.size() > max) {
            trim();
        }
    }

    int size() {
        return map.size();
    }

    private synchronized void trim() {
        int excess = map.size() - (max - max / 4);
        if (excess <= 0) {
            return;
        }
        List<Map.Entry<K, Slot<V>>> entries = new ArrayList<>(map.entrySet());
        entries.sort((a, b) -> Long.compare(a.getValue().used, b.getValue().used));
        for (int i = 0; i < excess && i < entries.size(); i++) {
            Map.Entry<K, Slot<V>> entry = entries.get(i);
            map.remove(entry.getKey(), entry.getValue());
        }
    }
}
