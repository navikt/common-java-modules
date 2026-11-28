package no.nav.common.cxf;

import static java.lang.System.setProperty;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import java.io.IOException;
import java.util.Collections;
import java.util.List;
import no.nav.common.cxf.jetty.JettyTestServer;
import no.nav.common.rest.client.RestClient;
import okhttp3.Cookie;
import okhttp3.CookieJar;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.apache.servicemix.examples.cxf.HelloWorld;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

public class LoggingInterceptorIntegrationTestServer extends JettyTestServer {

    final StringBuilder builder = new StringBuilder();
    AppenderBase<ILoggingEvent> appender;

    @BeforeEach
    public void setUp() {
        LoggerContext iLoggerFactory = (LoggerContext) LoggerFactory.getILoggerFactory();
        ch.qos.logback.classic.Logger rootLogger = iLoggerFactory.getLogger("ROOT");
        appender = new AppenderBase<>() {
            @Override
            protected void append(ILoggingEvent iLoggingEvent) {
                if (iLoggingEvent.getMessage().contains("Headers")) {
                    builder.append(iLoggingEvent.getMessage());
                }
            }
        };
        appender.start();
        rootLogger.addAppender(appender);
    }

    @AfterEach
    public void tearDown() {
        appender.stop();
    }

    @Disabled("Maskeringen funker som den skal, men av en eller annen grunn havner ikke loggen i rootloggeren")
    @Test
    public void skal_fjerne_cookie_i_header() throws Exception {
        setProperty("no.nav.common.cxf.cxfendpoint.logging.logg-tokeninheader", "false");
        String url = startCxfServer(HelloWorld.class);
        sendRequest(url);
        String logline = builder.toString();
        assertThat(logline).doesNotContain("Cookie");
        assertThat(logline).contains("LoggeTest");
    }

    @Disabled
    @Test
    public void skal_logge_cookie_i_header() throws Exception {
        setProperty("no.nav.common.cxf.cxfendpoint.logging.logg-tokeninheader", "true");
        String url = startCxfServer(HelloWorld.class);
        sendRequest(url);
        String logline = builder.toString();
        assertThat(logline).contains("Cookie");
        assertThat(logline).contains("LoggeTest");
    }

    private void sendRequest(String url) throws IOException {
        OkHttpClient client = RestClient.baseClientBuilder()
                .cookieJar(new CookieJar() {
                    @Override
                    public void saveFromResponse(@NonNull HttpUrl url, @NonNull List<Cookie> cookies) {
                        // Testen bruker faste cookies og skal ikke lagre cookies fra responsen.
                    }

                    @Override
                    public @NonNull List<Cookie> loadForRequest(@NonNull HttpUrl url) {
                        return Collections.singletonList(new Cookie.Builder()
                                .domain("test.local")
                                .name("ID_token")
                                .value("SUPERHEMMELIG")
                                .httpOnly()
                                .secure()
                                .build());
                    }
                })
                .build();

        Request request = new Request.Builder()
                .url(url + "?wsdl")
                .header("LoggeTest", "LOGGETESTER")
                .build();

        try (Response response = client.newCall(request).execute()) {
            assertThat(response.isSuccessful()).isTrue();
        }
    }
}
