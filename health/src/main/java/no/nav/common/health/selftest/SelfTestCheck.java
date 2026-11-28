package no.nav.common.health.selftest;

import lombok.Value;
import no.nav.common.health.HealthCheck;

@SuppressWarnings("ClassCanBeRecord")
@Value
public class SelfTestCheck {

    String description;

    boolean isCritical;

    HealthCheck check;
}
