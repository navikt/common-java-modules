package no.nav.common.rest.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static no.nav.common.test.wiremock.WireMockTestUtils.createWireMockExtension;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import no.nav.common.log.MDCConstants;
import no.nav.common.rest.client.LogRequestInterceptor.LogLevel;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

public class LogRequestInterceptorTest {
    @RegisterExtension
    public WireMockExtension wireMockRule = createWireMockExtension();

    private ListAppender<ILoggingEvent> filterAppender;

    @SuppressWarnings("LoggerInitializedWithForeignClass")
    private final Logger filterLogger = (Logger) LoggerFactory.getLogger(LogRequestInterceptor.class);

    private Map<String, String> previousContextMap;
    private ch.qos.logback.classic.Level previousLogLevel;

    @BeforeEach
    public void setUp() {
        previousContextMap = MDC.getCopyOfContextMap();
        MDC.clear();
        previousLogLevel = filterLogger.getLevel();
        filterLogger.setLevel(ch.qos.logback.classic.Level.TRACE);
        filterAppender = new ListAppender<>();
        filterAppender.start();
        filterLogger.addAppender(filterAppender);
    }

    @AfterEach
    public void tearDown() {
        filterLogger.detachAppender(filterAppender);
        filterAppender.stop();
        filterLogger.setLevel(previousLogLevel);
        if (previousContextMap == null) {
            MDC.clear();
        } else {
            MDC.setContextMap(previousContextMap);
        }
    }

    @Test
    public void filter_skal_logge_debug_hvis_suksess() throws IOException {
        OkHttpClient client = RestClient.baseClient();
        MDC.put(MDCConstants.MDC_CALL_ID, "CALL_ID");

        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort())
                .build();

        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200)));

        try (Response response = client.newCall(request).execute()) {
            assertThat(response.code()).isEqualTo(200);
            assertThat(filterAppender.list).hasSize(1);
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent -> iLoggingEvent.getLevel() == ch.qos.logback.classic.Level.DEBUG);
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent -> iLoggingEvent.getMDCPropertyMap().containsKey(MDCConstants.MDC_CALL_ID));
        }
    }

    @Test
    public void filter_skal_logge_warn_hvis_ikke_suksess() throws IOException {
        OkHttpClient client = RestClient.baseClient();
        MDC.put(MDCConstants.MDC_CALL_ID, "CALL_ID");

        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort())
                .build();

        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(500)));

        try (Response response = client.newCall(request).execute()) {
            assertThat(response.code()).isEqualTo(500);
            assertThat(filterAppender.list).hasSize(1);
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent -> iLoggingEvent.getLevel() == ch.qos.logback.classic.Level.WARN);
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent -> iLoggingEvent.getMDCPropertyMap().containsKey(MDCConstants.MDC_CALL_ID));
        }
    }

    @Test
    public void filter_skal_logge_error_ved_exception() {
        OkHttpClient client = RestClient.baseClientBuilder()
                .addInterceptor(chain -> {
                    throw new UnknownHostException("Syntetisk nettverksfeil");
                })
                .build();
        MDC.put(MDCConstants.MDC_CALL_ID, "CALL_ID");

        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort())
                .build();

        assertThrows(
                UnknownHostException.class,
                () -> client.newCall(request).execute().close());
        assertThat(filterAppender.list).hasSize(1);
        assertThat(filterAppender.list)
                .allMatch(iLoggingEvent -> iLoggingEvent.getLevel() == ch.qos.logback.classic.Level.ERROR);
        assertThat(filterAppender.list)
                .allMatch(iLoggingEvent -> iLoggingEvent.getMDCPropertyMap().containsKey(MDCConstants.MDC_CALL_ID));
    }

    @Test
    public void filter_skal_fjerne_query_params_fra_logmelding() throws IOException {
        OkHttpClient client = RestClient.baseClient();
        MDC.put(MDCConstants.MDC_CALL_ID, "CALL_ID");

        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort() + "?queryparm=ignored")
                .build();

        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200)));

        try (Response response = client.newCall(request).execute()) {
            assertThat(response.code()).isEqualTo(200);
            assertThat(filterAppender.list).hasSize(1);
            assertThat(filterAppender.list)
                    .allMatch(
                            iLoggingEvent -> iLoggingEvent.getFormattedMessage().contains("url=http://localhost"));
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent ->
                            !iLoggingEvent.getFormattedMessage().contains("queryparm"));
        }
    }

    @Test
    public void default_log_level_skal_folge_http_statusgrenser() throws IOException {
        LogRequestInterceptor interceptor = new LogRequestInterceptor();

        assertDefaultResponseLog(interceptor, 200, ch.qos.logback.classic.Level.DEBUG, "OUT");
        assertDefaultResponseLog(interceptor, 299, ch.qos.logback.classic.Level.DEBUG, "OUT");
        assertDefaultResponseLog(interceptor, 300, ch.qos.logback.classic.Level.WARN, "Request not successful:");
        assertDefaultResponseLog(interceptor, 404, ch.qos.logback.classic.Level.WARN, "Request not successful:");
        assertDefaultResponseLog(interceptor, 500, ch.qos.logback.classic.Level.WARN, "Request not successful:");
    }

    @Test
    public void with_log_level_skal_konfigurere_flere_statuskoder_og_beholde_standardniva() throws IOException {
        LogRequestInterceptor interceptor =
                new LogRequestInterceptor().withLogLevel(Map.of(404, LogLevel.INFO, 500, LogLevel.ERROR));

        assertResponseLog(interceptor, 404, ch.qos.logback.classic.Level.INFO, "OUT");
        assertResponseLog(interceptor, 500, ch.qos.logback.classic.Level.ERROR, "Request not successful:");
        assertResponseLog(interceptor, 200, ch.qos.logback.classic.Level.DEBUG, "OUT");
    }

    @Test
    public void with_log_level_skal_avvise_null_map_og_nivaa_med_en_gang() {
        LogRequestInterceptor interceptor = new LogRequestInterceptor();

        assertThrows(NullPointerException.class, () -> interceptor.withLogLevel(null));
        assertThrows(NullPointerException.class, () -> interceptor.withLogLevel(Collections.singletonMap(404, null)));
    }

    @Test
    public void with_log_level_skal_kopiere_innsendt_map() throws IOException {
        Map<Integer, LogLevel> logLevels = new HashMap<>();
        logLevels.put(404, LogLevel.INFO);
        LogRequestInterceptor interceptor = new LogRequestInterceptor().withLogLevel(logLevels);

        logLevels.put(404, LogLevel.ERROR);
        logLevels.put(500, LogLevel.TRACE);

        assertResponseLog(interceptor, 404, ch.qos.logback.classic.Level.INFO, "OUT");
        assertResponseLog(interceptor, 500, ch.qos.logback.classic.Level.WARN, "Request not successful:");
    }

    @Test
    public void default_log_level_skal_bekreftes_for_gyldige_http_svar() throws IOException {
        int[] statusCodes = {200, 299, 300, 404, 500};
        ch.qos.logback.classic.Level[] expectedLevels = {
            ch.qos.logback.classic.Level.DEBUG,
            ch.qos.logback.classic.Level.DEBUG,
            ch.qos.logback.classic.Level.WARN,
            ch.qos.logback.classic.Level.WARN,
            ch.qos.logback.classic.Level.WARN
        };

        for (int i = 0; i < statusCodes.length; i++) {
            wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(statusCodes[i])));
            try (Response response = RestClient.baseClient()
                    .newCall(new Request.Builder()
                            .url("http://localhost:" + wireMockRule.getPort())
                            .build())
                    .execute()) {
                assertThat(response.code()).isEqualTo(statusCodes[i]);
            }
            assertThat(filterAppender.list).hasSize(1);
            assertThat(filterAppender.list.get(0).getLevel()).isEqualTo(expectedLevels[i]);
            filterAppender.list.clear();
        }
    }

    @Test
    public void custom_status_level_skal_beholde_standardnivaa_for_ovrige_statuser() throws IOException {
        LogRequestInterceptor interceptor = new LogRequestInterceptor().withLogLevel(Map.of(404, LogLevel.INFO));
        OkHttpClient client = RestClient.baseClientBuilder(interceptor).build();
        MDC.put(MDCConstants.MDC_CALL_ID, "CALL_ID");
        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(404)));

        try (Response response = client.newCall(new Request.Builder()
                        .url("http://localhost:" + wireMockRule.getPort() + "?queryparm=ignored")
                        .build())
                .execute()) {
            assertThat(response.code()).isEqualTo(404);
        }

        assertThat(filterAppender.list).hasSize(1);
        ILoggingEvent event = filterAppender.list.get(0);
        assertThat(event.getLevel()).isEqualTo(ch.qos.logback.classic.Level.INFO);
        assertThat(event.getFormattedMessage())
                .matches("OUT status=404 method=GET time=\\d+ms url=http://localhost:[0-9]+/?");
        assertThat(event.getFormattedMessage()).doesNotContain("queryparm");
        assertThat(event.getMDCPropertyMap()).containsKey(MDCConstants.MDC_CALL_ID);

        filterAppender.list.clear();
        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200)));
        try (Response response = client.newCall(new Request.Builder()
                        .url("http://localhost:" + wireMockRule.getPort())
                        .build())
                .execute()) {
            assertThat(response.code()).isEqualTo(200);
        }
        assertThat(filterAppender.list).hasSize(1);
        assertThat(filterAppender.list.get(0).getLevel()).isEqualTo(ch.qos.logback.classic.Level.DEBUG);
        assertThat(filterAppender.list.get(0).getFormattedMessage())
                .matches("OUT status=200 method=GET time=\\d+ms url=http://localhost:[0-9]+/?");

        filterAppender.list.clear();
        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(500)));
        try (Response response = client.newCall(new Request.Builder()
                        .url("http://localhost:" + wireMockRule.getPort())
                        .build())
                .execute()) {
            assertThat(response.code()).isEqualTo(500);
        }
        assertThat(filterAppender.list).hasSize(1);
        assertThat(filterAppender.list.get(0).getLevel()).isEqualTo(ch.qos.logback.classic.Level.WARN);
    }

    @Test
    public void interceptor_skal_stotte_alle_loggnivaa_via_http_kall() throws IOException {
        LogLevel[] levels = {LogLevel.TRACE, LogLevel.DEBUG, LogLevel.INFO, LogLevel.WARN, LogLevel.ERROR};
        for (LogLevel level : levels) {
            LogRequestInterceptor interceptor = new LogRequestInterceptor().withLogLevel(Map.of(200, level));
            OkHttpClient client = RestClient.baseClientBuilder(interceptor).build();
            wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200)));
            try (Response response = client.newCall(new Request.Builder()
                            .url("http://localhost:" + wireMockRule.getPort())
                            .build())
                    .execute()) {
                assertThat(response.code()).isEqualTo(200);
            }

            assertThat(filterAppender.list).hasSize(1);
            assertThat(filterAppender.list.get(0).getLevel())
                    .isEqualTo(ch.qos.logback.classic.Level.toLevel(level.name()));
            assertThat(filterAppender.list.get(0).getFormattedMessage())
                    .matches((level == LogLevel.WARN || level == LogLevel.ERROR ? "Request not successful:" : "OUT")
                            + " status=200 method=GET time=\\d+ms url=http://localhost:[0-9]+/?");
            filterAppender.list.clear();
        }
    }

    private void assertDefaultResponseLog(
            LogRequestInterceptor interceptor,
            int statusCode,
            ch.qos.logback.classic.Level expectedLevel,
            String prefix)
            throws IOException {
        assertResponseLog(interceptor, statusCode, expectedLevel, prefix);
    }

    private void assertResponseLog(
            LogRequestInterceptor interceptor,
            int statusCode,
            ch.qos.logback.classic.Level expectedLevel,
            String prefix)
            throws IOException {
        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(statusCode)));
        OkHttpClient client = RestClient.baseClientBuilder(interceptor).build();
        try (Response response = client.newCall(new Request.Builder()
                        .url("http://localhost:" + wireMockRule.getPort())
                        .build())
                .execute()) {
            assertThat(response.code()).isEqualTo(statusCode);
        }
        assertThat(filterAppender.list).hasSize(1);
        ILoggingEvent event = filterAppender.list.get(0);
        assertThat(event.getLevel()).isEqualTo(expectedLevel);
        assertThat(event.getFormattedMessage()).startsWith(prefix + " status=" + statusCode);
        filterAppender.list.clear();
    }
}
