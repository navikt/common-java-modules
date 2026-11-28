package no.nav.common.utils;

import java.util.Objects;
import java.util.Optional;

@SuppressWarnings("unused")
public class StringUtils {

    public static boolean notNullOrEmpty(String string) {
        return string != null && !string.trim().isEmpty();
    }

    public static boolean isEqualIgnoreCase(String a, String b) {
        if (a == null || b == null) {
            return Objects.equals(a, b);
        }

        // Beholder tidligere locale- og Unicode-semantikk for bakoverkompatibilitet.
        //noinspection StringOperationCanBeSimplified
        return a.toLowerCase().equals(b.toLowerCase());
    }

    public static Optional<String> of(String string) {
        return Optional.ofNullable(string).filter(StringUtils::notNullOrEmpty);
    }

    public static boolean nullOrEmpty(String string) {
        return !notNullOrEmpty(string);
    }

    public static String assertNotNullOrEmpty(String string) {
        if (nullOrEmpty(string)) {
            throw new IllegalStateException();
        }
        return string;
    }

    public static String toString(Object o) {
        return o != null ? o.toString() : "";
    }

    public static String substring(String string, int fromIndex) {
        if (string == null) {
            return "";
        }
        //noinspection MathClampMigration
        return string.substring(Math.max(0, Math.min(fromIndex, string.length())));
    }

    @SuppressWarnings("MathClampMigration")
    public static String substring(String string, int fromIndex, int toIndex) {
        if (string == null) {
            return "";
        }
        int length = string.length();
        int fromIndexBounded = Math.max(0, Math.min(fromIndex, length));
        return string.substring(fromIndexBounded, Math.max(fromIndexBounded, Math.min(toIndex, length)));
    }
}
