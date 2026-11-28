package no.nav.common.auth.oidc.discovery;

import com.fasterxml.jackson.annotation.JsonAlias;

@SuppressWarnings("unused")
public class OidcDiscoveryConfiguration {

    @JsonAlias("jwks_uri")
    public String jwksUri;

    @JsonAlias("token_endpoint")
    public String tokenEndpoint;

    @JsonAlias("authorization_endpoint")
    public String authorizationEndpoint;

    public String issuer;
}
