package no.nav.common.featuretoggle;

import io.getunleash.UnleashContext;
import io.getunleash.strategy.Strategy;
import java.util.Map;
import no.nav.common.utils.EnvironmentUtils;
import org.jetbrains.annotations.NotNull;

public class ByClusterStrategy implements Strategy {

    @Override
    public @NotNull String getName() {
        return "byCluster";
    }

    @Override
    public boolean isEnabled(@NotNull Map<String, String> map, @NotNull UnleashContext unleashContext) {
        return ToggleChecker.isToggleEnabled("cluster", map, ByClusterStrategy::isCluster);
    }

    private static boolean isCluster(String toggleClusterName) {
        String clusterName = EnvironmentUtils.getClusterName().orElse("NO_CLUSTER_NAME");
        return clusterName.equalsIgnoreCase(toggleClusterName);
    }
}
