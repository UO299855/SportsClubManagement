package ips.clubmanagement.util;

import java.util.Collection;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class CollectionsUtil {

    private CollectionsUtil(){}

    public static <S,T> Set<T> toSet(Collection<S> input, Function<S,T> mapping) {
        return input
                .stream()
                .map(mapping)
                .collect(Collectors.toSet());
    }

    public static <T> Set<T> toSet(Collection<T> input) {
        return toSet(input, t -> t);
    }

    public static <S,T> Map<S,T> toMap(Stream<Entry<S,T>> entries) {
        return toMap(entries, Entry::getKey, Entry::getValue);
    }

    public static <K,S,T> Map<S,T> toMap(Stream<K> input, Function<K,S> keyFunc, Function<K,T> valueFunc) {
        return input
                .collect(Collectors.toMap(
                        keyFunc,
                        valueFunc
                ));
    }

    public static <K,S> Map<S,K> toMap(Stream<K> input, Function<K,S> keyFunc) {
        return toMap(input, keyFunc, item -> item);
    }

    public static <K,S,T> Map<S,T> toMap(Collection<K> input, Function<K,S> keyFunc, Function<K,T> valueFunc) {
        return toMap(input.stream(), keyFunc, valueFunc);
    }

    public static <K,S> Map<S,K> toMap(Collection<K> input, Function<K,S> keyFunc) {
        return toMap(input.stream(),keyFunc);
    }
}
