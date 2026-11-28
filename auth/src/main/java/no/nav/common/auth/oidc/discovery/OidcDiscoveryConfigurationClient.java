package no.nav.common.auth.oidc.discovery;

import static no.nav.common.rest.client.RestUtils.parseJsonResponseOrThrow;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import no.nav.common.rest.client.RestClient;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

@Slf4j
public class OidcDiscoveryConfigurationClient {

    private final OkHttpClient client;

    public OidcDiscoveryConfigurationClient() {
        this(RestClient.baseClient());
    }

    public OidcDiscoveryConfigurationClient(OkHttpClient client) {
        this.client = client;
    }

    @SneakyThrows
    public OidcDiscoveryConfiguration fetchDiscoveryConfiguration(String discoveryUrl) {
        Request request = new Request.Builder().url(discoveryUrl).get().build();

        try (Response response = client.newCall(request).execute()) {
            return parseJsonResponseOrThrow(response, OidcDiscoveryConfiguration.class);
        } catch (Exception e) {
            log.error("Failed to retrieve discovery configuration from {}", discoveryUrl, e);
            throw e;
        }
    }
}
