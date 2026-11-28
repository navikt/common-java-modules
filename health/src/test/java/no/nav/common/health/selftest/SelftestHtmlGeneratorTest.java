package no.nav.common.health.selftest;

import static no.nav.common.health.selftest.SelfTestUtils.checkAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import no.nav.common.health.HealthCheckResult;
import org.junit.jupiter.api.Test;

public class SelftestHtmlGeneratorTest {

    @Test
    public void should_generate_selftest_html() throws IOException {
        List<SelfTestCheck> selftestChecks = List.of(
                new SelfTestCheck("Check 1", false, HealthCheckResult::healthy),
                new SelfTestCheck(
                        "Check 2", true, () -> HealthCheckResult.unhealthy("Something went wrong with check 2 :(")),
                new SelfTestCheck(
                        "Check 3", false, () -> HealthCheckResult.unhealthy("Something went wrong with check 3 :(")),
                new SelfTestCheck(
                        "Check 4", true, () -> HealthCheckResult.unhealthy("Something went wrong with check 4 :(")));

        List<SelftTestCheckResult> checkResults = checkAll(selftestChecks);

        String selftestHtml = SelftestHtmlGenerator.generate(checkResults, "test", LocalDateTime.MIN);
        String cleanedSelfTestHtml = cleanHtml(selftestHtml).replaceAll("\\dms", "Xms");

        String expectedSelfTestHtml;

        try (var inputStream = this.getClass().getResourceAsStream("/expected-selftest.html")) {
            expectedSelfTestHtml = new String(inputStream.readAllBytes());
        }

        String cleanedExpectedSelftestHtml = cleanHtml(expectedSelfTestHtml);

        assertEquals(cleanedExpectedSelftestHtml, cleanedSelfTestHtml);
    }

    private static String cleanHtml(String html) {
        return html.replace(" ", "").replace("\t", "").replace("\r", "");
    }
}
