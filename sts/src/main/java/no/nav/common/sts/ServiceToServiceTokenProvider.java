package no.nav.common.sts;

/**
 * Provides tokens for service to service authentication where each services requires a specific token
 */
@SuppressWarnings("unused")
public interface ServiceToServiceTokenProvider {

    String getServiceToken(String serviceName, String namespace, String cluster);
}
