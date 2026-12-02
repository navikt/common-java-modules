package no.nav.common.rest.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static no.nav.common.rest.filter.LogRequestFilter.NAV_CALL_ID_HEADER_NAME;
import static no.nav.common.rest.filter.LogRequestFilter.NAV_CONSUMER_ID_HEADER_NAME;
import static no.nav.common.test.wiremock.WireMockTestUtils.createWireMockExtension;
import static no.nav.common.utils.EnvironmentUtils.NAIS_APP_NAME_PROPERTY_NAME;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.io.IOException;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import no.nav.common.log.MDCConstants;
import no.nav.common.rest.client.LogRequestInterceptor.LogLevel;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.slf4j.MDC;

public class RestClientTest {

    @RegisterExtension
    public WireMockExtension wireMockRule = createWireMockExtension();

    private Properties originalProperties;
    private Map<String, String> originalContextMap;

    @BeforeEach
    public void setUp() {
        originalProperties = (Properties) System.getProperties().clone();
        originalContextMap = MDC.getCopyOfContextMap();
        MDC.clear();
    }

    @AfterEach
    public void tearDown() {
        try {
            System.setProperties(originalProperties);
        } finally {
            if (originalContextMap == null) {
                MDC.clear();
            } else {
                MDC.setContextMap(originalContextMap);
            }
        }
    }

    @Test
    public void client_skal_legge_pa_headers() throws IOException {
        OkHttpClient client = RestClient.baseClient();

        MDC.put(MDCConstants.MDC_CALL_ID, "CALL_ID");
        System.setProperty(NAIS_APP_NAME_PROPERTY_NAME, "test");

        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort())
                .build();

        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200)));

        try (Response ignored = client.newCall(request).execute()) {
            wireMockRule.verify(getRequestedFor(anyUrl())
                    .withHeader(NAV_CALL_ID_HEADER_NAME, equalTo("CALL_ID"))
                    .withHeader(NAV_CONSUMER_ID_HEADER_NAME, equalTo("test")));
        }
    }

    @Test
    public void client_skal_legge_pa_call_id_header_med_job_id() throws IOException {
        OkHttpClient client = RestClient.baseClient();

        MDC.put(MDCConstants.MDC_JOB_ID, "JOB_ID");
        System.setProperty(NAIS_APP_NAME_PROPERTY_NAME, "test");

        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort())
                .build();

        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200)));

        try (Response ignored = client.newCall(request).execute()) {
            wireMockRule.verify(getRequestedFor(anyUrl()).withHeader(NAV_CALL_ID_HEADER_NAME, equalTo("JOB_ID")));
        }
    }

    @Test
    public void client_skal_legge_pa_ny_call_id_hvis_call_id_mangler() throws IOException {
        OkHttpClient client = RestClient.baseClient();

        MDC.remove(MDCConstants.MDC_CALL_ID);
        System.setProperty(NAIS_APP_NAME_PROPERTY_NAME, "test");

        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort())
                .build();

        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(200)));

        var idPattern = matching("^[a-z0-9]{30}(\\w*)$");

        try (Response ignored = client.newCall(request).execute()) {
            wireMockRule.verify(getRequestedFor(anyUrl()).withHeader(NAV_CALL_ID_HEADER_NAME, idPattern));
        }
    }

    @Test
    public void base_client_builder_skal_bruke_eksakt_innsendt_interceptor_og_beholde_standardinnstillinger() {
        LogRequestInterceptor interceptor = new LogRequestInterceptor();
        OkHttpClient client = RestClient.baseClientBuilder(interceptor).build();

        assertThat(client.interceptors()).containsExactly(interceptor);
        assertThat(client.connectTimeoutMillis()).isEqualTo((int) TimeUnit.SECONDS.toMillis(5));
        assertThat(client.readTimeoutMillis()).isEqualTo((int) TimeUnit.SECONDS.toMillis(5));
        assertThat(client.writeTimeoutMillis()).isEqualTo((int) TimeUnit.SECONDS.toMillis(5));
        assertThat(client.followRedirects()).isFalse();

        OkHttpClient standardClient = RestClient.baseClientBuilder().build();
        assertThat(standardClient.interceptors()).hasSize(1);
        assertThat(standardClient.interceptors().getFirst()).isInstanceOf(LogRequestInterceptor.class);
        assertThat(standardClient.connectTimeoutMillis()).isEqualTo((int) TimeUnit.SECONDS.toMillis(5));
        assertThat(standardClient.readTimeoutMillis()).isEqualTo((int) TimeUnit.SECONDS.toMillis(5));
        assertThat(standardClient.writeTimeoutMillis()).isEqualTo((int) TimeUnit.SECONDS.toMillis(5));
        assertThat(standardClient.followRedirects()).isFalse();
    }

    @Test
    public void custom_interceptor_skal_fortsatt_legge_pa_headers() throws IOException {
        OkHttpClient client = RestClient.baseClientBuilder(
                        new LogRequestInterceptor().withLogLevel(Map.of(404, LogLevel.INFO)))
                .build();
        MDC.put(MDCConstants.MDC_CALL_ID, "CALL_ID");
        System.setProperty(NAIS_APP_NAME_PROPERTY_NAME, "test");
        Request request = new Request.Builder()
                .url("http://localhost:" + wireMockRule.getPort())
                .build();
        wireMockRule.stubFor(get(anyUrl()).willReturn(aResponse().withStatus(404)));

        try (Response ignored = client.newCall(request).execute()) {
            wireMockRule.verify(getRequestedFor(anyUrl())
                    .withHeader(NAV_CALL_ID_HEADER_NAME, equalTo("CALL_ID"))
                    .withHeader(NAV_CONSUMER_ID_HEADER_NAME, equalTo("test")));
        }
    }
}
