package no.nav.common.auth.test_provider;

import lombok.Builder;
import lombok.Value;
import lombok.experimental.Accessors;

@Builder
@Value
@Accessors(fluent = true)
public class JwtTestTokenIssuerConfig {
    public String id;
    public String issuer;
    public String audience;
    public String algorithm;
}
