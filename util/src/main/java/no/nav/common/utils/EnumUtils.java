package no.nav.common.utils;

import java.util.Arrays;
import java.util.Optional;

@SuppressWarnings("unused")
public class EnumUtils {

    @SuppressWarnings("rawtypes")
    public static <T extends Enum> Optional<T> valueOf(Class<T> enumClass, String name) {
        return Arrays.stream(enumClass.getEnumConstants())
                .filter(e -> e.name().equals(name))
                .findAny();
    }
}
