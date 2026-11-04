package ips.clubmanagement.util;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CollectionsUtil {

    private CollectionsUtil(){}

    public static <S,T> Set<T> toSet(Collection<S> input, Function<S,T> mapping) {
        return input
                .stream()
                .map(mapping)
                .collect(Collectors.toSet());
    }

    public static <K,S,T> Map<S,T> toMap(Collection<K> input, Function<K,S> keyFunc, Function<K,T> valueFunc) {
        return input
                .stream()
                .collect(Collectors.toMap(
                   keyFunc,
                   valueFunc
                ));
    }
}
