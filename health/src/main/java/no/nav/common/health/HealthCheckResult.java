package no.nav.common.health;

import java.util.Optional;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;

@SuppressWarnings("unused")
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class HealthCheckResult {

    @Getter
    private final boolean isHealthy;

    private final String errorMessage;

    private final Throwable error;

    public static HealthCheckResult unhealthy(String errorMessage, Throwable error) {
        return new HealthCheckResult(false, errorMessage, error);
    }

    public static HealthCheckResult unhealthy(Throwable error) {
        return new HealthCheckResult(false, null, error);
    }

    public static HealthCheckResult unhealthy(String errorMessage) {
        return new HealthCheckResult(false, errorMessage, null);
    }

    public static HealthCheckResult healthy() {
        return new HealthCheckResult(true, null, null);
    }

    public boolean isUnhealthy() {
        return !isHealthy;
    }

    public Optional<String> getErrorMessage() {
        if (errorMessage != null) {
            return Optional.of(errorMessage);
        } else if (error != null) {
            return Optional.of(error.getMessage());
        }

        return Optional.empty();
    }

    public Optional<Throwable> getError() {
        return Optional.ofNullable(error);
    }
}
