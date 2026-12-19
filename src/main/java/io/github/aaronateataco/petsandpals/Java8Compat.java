package io.github.aaronateataco.petsandpals;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Java 8 stand-ins for the Java 9+ collection factories. The Minecraft 1.16.5 jar is built
 * for Java 8, and Stonecutter points the factory calls here on that version only.
 */
public final class Java8Compat {
    private Java8Compat() {}

    @SafeVarargs
    public static <T> List<T> listOf(T... items) {
        return Collections.unmodifiableList(new ArrayList<>(Arrays.asList(items)));
    }

    public static <T> List<T> listCopyOf(Collection<? extends T> items) {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    @SafeVarargs
    public static <T> Set<T> setOf(T... items) {
        return Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(items)));
    }

    public static <K, V> Map.Entry<K, V> mapEntry(K key, V value) {
        return new AbstractMap.SimpleImmutableEntry<>(key, value);
    }

    @SafeVarargs
    public static <K, V> Map<K, V> mapOfEntries(Map.Entry<? extends K, ? extends V>... entries) {
        Map<K, V> map = new LinkedHashMap<>();
        for (Map.Entry<? extends K, ? extends V> entry : entries) {
            // fail fast like the Java 9 factory: no nulls, no duplicate keys
            K key = java.util.Objects.requireNonNull(entry.getKey());
            V value = java.util.Objects.requireNonNull(entry.getValue());
            if (map.put(key, value) != null) throw new IllegalArgumentException("duplicate key: " + key);
        }
        return Collections.unmodifiableMap(map);
    }

    public static <T> T orElse(T value, T fallback) {
        return value != null ? value : fallback;
    }
}
