package no.nav.common.rest.client;

import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;

public class RestClient {

    private static OkHttpClient client;

    public static OkHttpClient baseClient() {
        if (client == null) {
            client = baseClientBuilder().build();
        }

        return client;
    }

    public static OkHttpClient.Builder baseClientBuilder() {
        return baseClientBuilder(new LogRequestInterceptor());
    }

    /** Creates a base client builder using the supplied request logging interceptor. */
    public static OkHttpClient.Builder baseClientBuilder(LogRequestInterceptor logRequestInterceptor) {
        return new OkHttpClient.Builder()
                .addInterceptor(logRequestInterceptor)
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .writeTimeout(5, TimeUnit.SECONDS)
                .followRedirects(false);
    }

    public static void setBaseClient(OkHttpClient baseClient) {
        if (client != null) {
            throw new IllegalStateException("Base client is already initialized");
        }

        client = baseClient;
    }
}
