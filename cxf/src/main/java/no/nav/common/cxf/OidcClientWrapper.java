package no.nav.common.cxf;

import org.apache.cxf.endpoint.Client;

public class OidcClientWrapper {

    public static void configureStsForOnBehalfOfWithJWT(Client client, StsConfig stsConfig) {
        STSConfigurationUtil.configureSts(client, stsConfig, StsType.ON_BEHALF_OF_WITH_JWT);
    }
}
