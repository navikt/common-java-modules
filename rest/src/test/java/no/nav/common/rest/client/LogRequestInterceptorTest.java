package no.nav.common.rest.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static no.nav.common.test.wiremock.WireMockTestUtils.createWireMockExtension;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.qos.logback.classic.Level;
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
    private Level previousLogLevel;

    @BeforeEach
    public void setUp() {
        previousContextMap = MDC.getCopyOfContextMap();
        MDC.clear();
        previousLogLevel = filterLogger.getLevel();
        filterLogger.setLevel(Level.TRACE);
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
            assertThat(filterAppender.list).allMatch(iLoggingEvent -> iLoggingEvent.getLevel() == Level.DEBUG);
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent ->
                            iLoggingEvent.getFormattedMessage().matches(expectedSuccessLogMessage(200)));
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
            assertThat(filterAppender.list).allMatch(iLoggingEvent -> iLoggingEvent.getLevel() == Level.WARN);
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent ->
                            iLoggingEvent.getFormattedMessage().matches(expectedNotSuccessfulLogMessage(500)));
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
        assertThat(filterAppender.list).allMatch(iLoggingEvent -> iLoggingEvent.getLevel() == Level.ERROR);
        assertThat(filterAppender.list)
                .allMatch(iLoggingEvent -> iLoggingEvent.getFormattedMessage().matches(expectedFailedLogMessage()));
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
                    .allMatch(iLoggingEvent ->
                            iLoggingEvent.getFormattedMessage().matches(expectedSuccessLogMessage(200)));
            assertThat(filterAppender.list)
                    .allMatch(iLoggingEvent ->
                            !iLoggingEvent.getFormattedMessage().contains("queryparm"));
        }
    }

    @Test
    public void default_log_level_skal_folge_http_statusgrenser() throws IOException {
        for (int statusCode : new int[] {200, 299, 300, 404, 500}) {
            boolean successful = statusCode >= 200 && statusCode < 300;
            Level expectedLevel = successful ? Level.DEBUG : Level.WARN;
            String expectedMessage =
                    successful ? expectedSuccessLogMessage(statusCode) : expectedNotSuccessfulLogMessage(statusCode);
            assertResponseLog(RestClient.baseClient(), statusCode, expectedLevel, expectedMessage);
        }
    }

    @Test
    public void interceptor_skal_stotte_alle_loggnivaa() throws IOException {
        for (LogLevel level : LogLevel.values()) {
            Level expectedLevel = Level.valueOf(level.name());
            String expectedMessage = level == LogLevel.WARN || level == LogLevel.ERROR
                    ? expectedNotSuccessfulLogMessage(200)
                    : expectedSuccessLogMessage(200);
            LogRequestInterceptor interceptor = new LogRequestInterceptor(Map.of(200, level));

            assertResponseLog(RestClient.baseClientBuilder(interceptor).build(), 200, expectedLevel, expectedMessage);
        }
    }

    @Test
    public void custom_log_levels_skal_beholde_standardniva_for_ovrige_statuser() throws IOException {
        LogRequestInterceptor interceptor = new LogRequestInterceptor(Map.of(404, LogLevel.INFO, 500, LogLevel.ERROR));

        assertResponseLog(
                RestClient.baseClientBuilder(interceptor).build(), 404, Level.INFO, expectedSuccessLogMessage(404));
        assertResponseLog(
                RestClient.baseClientBuilder(interceptor).build(),
                500,
                Level.ERROR,
                expectedNotSuccessfulLogMessage(500));
        assertResponseLog(
                RestClient.baseClientBuilder(interceptor).build(), 200, Level.DEBUG, expectedSuccessLogMessage(200));
        assertResponseLog(
                RestClient.baseClientBuilder(interceptor).build(),
                400,
                Level.WARN,
                expectedNotSuccessfulLogMessage(400));
    }

    @Test
    public void constructor_skal_avvise_null_map_og_nivaa() {
        assertThrows(NullPointerException.class, () -> new LogRequestInterceptor(null));
        assertThrows(NullPointerException.class, () -> new LogRequestInterceptor(Collections.singletonMap(404, null)));
    }

    @Test
    public void constructor_skal_kopiere_innsendt_map() throws IOException {
        Map<Integer, LogLevel> logLevels = new HashMap<>();
        logLevels.put(404, LogLevel.INFO);
        LogRequestInterceptor interceptor = new LogRequestInterceptor(logLevels);

        logLevels.put(404, LogLevel.ERROR);
        logLevels.put(500, LogLevel.TRACE);

        assertResponseLog(
                RestClient.baseClientBuilder(interceptor).build(), 404, Level.INFO, expectedSuccessLogMessage(404));
        assertResponseLog(
                RestClient.baseClientBuilder(interceptor).build(),
                500,
                Level.WARN,
                expectedNotSuccessfulLogMessage(500));
    }

    private void assertResponseLog(OkHttpClient client, int statusCode, Level expectedLevel, String expectedMessage)
            throws IOException {
        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(statusCode)));
        try (Response response = client.newCall(new Request.Builder()
                        .url("http://localhost:" + wireMockRule.getPort())
                        .build())
                .execute()) {
            assertThat(response.code()).isEqualTo(statusCode);
        }
        assertThat(filterAppender.list).hasSize(1);
        ILoggingEvent event = filterAppender.list.getFirst();
        assertThat(event.getLevel()).isEqualTo(expectedLevel);
        assertThat(event.getFormattedMessage()).matches(expectedMessage);
        filterAppender.list.clear();
    }

    private static String expectedSuccessLogMessage(int statusCode) {
        return "OUT status=" + statusCode + " method=GET time=\\d+ms url=http://localhost:[0-9]+/?";
    }

    private static String expectedNotSuccessfulLogMessage(int statusCode) {
        return "Request not successful: status=" + statusCode + " method=GET time=\\d+ms url=http://localhost:[0-9]+/?";
    }

    private static String expectedFailedLogMessage() {
        return "Request failed: method=GET time=\\d+ms url=http://localhost:[0-9]+/?";
    }
}
