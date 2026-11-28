package no.nav.common.auth.test_provider;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.jose4j.jwk.JsonWebKeySet;

@SuppressWarnings("unused")
public class JwtTestTokenUtil {

    public static JwtTestTokenIssuer testTokenIssuer(JwtTestTokenIssuerConfig config) {
        return new JwtTestTokenIssuer(config);
    }

    public static String getKeySetJson(JwtTestTokenIssuer... issuers) {
        return new JsonWebKeySet(Arrays.stream(issuers).map(x -> x.key).collect(Collectors.toList())).toJson();
    }
}
