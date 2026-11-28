package no.nav.common.health.selftest;

import java.util.List;
import lombok.Getter;

@SuppressWarnings("ClassCanBeRecord")
public class SelfTestChecks {

    @Getter
    private final List<SelfTestCheck> selfTestChecks;

    public SelfTestChecks(List<SelfTestCheck> selfTestChecks) {
        this.selfTestChecks = selfTestChecks;
    }
}
