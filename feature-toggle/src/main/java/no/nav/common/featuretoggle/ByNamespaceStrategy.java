package no.nav.common.featuretoggle;

import io.getunleash.UnleashContext;
import io.getunleash.strategy.Strategy;
import java.util.Map;
import no.nav.common.utils.EnvironmentUtils;
import org.jetbrains.annotations.NotNull;

public class ByNamespaceStrategy implements Strategy {

    @Override
    public @NotNull String getName() {
        return "byNamespace";
    }

    @Override
    public boolean isEnabled(@NotNull Map<String, String> map, @NotNull UnleashContext unleashContext) {
        return ToggleChecker.isToggleEnabled("namespace", map, ByNamespaceStrategy::isNamespace);
    }

    private static boolean isNamespace(String toggleNamespace) {
        String namespace = EnvironmentUtils.getNamespace().orElse("NO_NAMESPACE");
        return namespace.equalsIgnoreCase(toggleNamespace);
    }
}
