package no.nav.common.job.leader_election;

import java.net.InetAddress;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import no.nav.common.json.JsonUtils;
import no.nav.common.utils.EnvironmentUtils;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

@Slf4j
public class LeaderElectionHttpClient implements LeaderElectionClient {

    private final OkHttpClient client;

    public LeaderElectionHttpClient() {
        this.client = new OkHttpClient();
    }

    @SneakyThrows
    @Override
    public boolean isLeader() {
        String electorPath = EnvironmentUtils.getRequiredProperty("ELECTOR_PATH");

        @SuppressWarnings("HttpUrlsUsage")
        Request request =
                new Request.Builder().url("http://" + electorPath).get().build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                log.error(
                        "Received unexpected status from leader election sidecar {}:{}",
                        response.code(),
                        response.message());
                return false;
            }

            LeaderResponse leader = JsonUtils.fromJson(response.body().string(), LeaderResponse.class);

            return InetAddress.getLocalHost().getHostName().equals(leader.getName());
        } catch (Exception e) {
            log.error("Failed to check if pod is leader", e);
            return false;
        }
    }
}
