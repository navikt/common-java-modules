package no.nav.common.utils;

import lombok.SneakyThrows;

public class ExceptionUtils {
    @SuppressWarnings("UnusedReturnValue")
    @SneakyThrows
    public static RuntimeException throwUnchecked(Throwable e) {
        throw e;
    }

    public static Throwable getRootCause(Throwable throwable) {
        Throwable cause = throwable.getCause();
        if (cause != null) {
            return getRootCause(cause);
        } else {
            return throwable;
        }
    }
}
