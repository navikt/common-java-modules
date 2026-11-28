package no.nav.common.sts;

/**
 * Provides tokens that uses OAuth 2.0 scope
 * See: <a href="https://oauth.net/2/scope">...</a>
 */
public interface ScopedTokenProvider {

    String getToken(String scope);
}
