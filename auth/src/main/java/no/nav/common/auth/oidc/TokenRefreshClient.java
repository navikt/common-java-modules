package no.nav.common.auth.oidc;

import static no.nav.common.rest.client.RestUtils.getBodyStr;
import static no.nav.common.rest.client.RestUtils.parseJsonResponseOrThrow;
import static no.nav.common.rest.client.RestUtils.toJsonRequestBody;

import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import no.nav.common.rest.client.RestClient;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

@Slf4j
public class TokenRefreshClient {

    private final OkHttpClient client;

    public TokenRefreshClient() {
        this(RestClient.baseClient());
    }

    public TokenRefreshClient(OkHttpClient client) {
        this.client = client;
    }

    @SneakyThrows
    public String refreshIdToken(String refreshUrl, String refreshToken) {
        Request request = new Request.Builder()
                .url(refreshUrl)
                .post(toJsonRequestBody(new RefreshIdTokenRequest(refreshToken)))
                .build();

        try (Response response = client.newCall(request).execute()) {

            if (response.code() >= 300) {
                String responseStr = getBodyStr(response).orElse("");
                throw new RuntimeException(String.format(
                        "Received unexpected status %d from %s when refreshing id token. Response: %s",
                        response.code(), refreshUrl, responseStr));
            }

            return parseJsonResponseOrThrow(response, RefreshIdTokenResponse.class).idToken;
        } catch (Exception e) {
            log.error("Failed to refresh token with URL {}", refreshUrl, e);
            throw e;
        }
    }

    public static class RefreshIdTokenRequest {
        public String refreshToken;

        @SuppressWarnings("unused")
        public RefreshIdTokenRequest() {}

        public RefreshIdTokenRequest(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    @SuppressWarnings("unused")
    public static class RefreshIdTokenResponse {
        public String idToken;

        public RefreshIdTokenResponse() {}

        public RefreshIdTokenResponse(String idToken) {
            this.idToken = idToken;
        }
    }
}
