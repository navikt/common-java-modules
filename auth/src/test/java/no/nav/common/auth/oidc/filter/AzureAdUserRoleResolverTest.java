package no.nav.common.auth.oidc.filter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nimbusds.jwt.JWTClaimsSet;
import no.nav.common.auth.context.UserRole;
import org.junit.jupiter.api.Test;

public class AzureAdUserRoleResolverTest {

    @Test
    public void resolve_subEqualsOid_returnsSystemUser() {
        AzureAdUserRoleResolver resolver = new AzureAdUserRoleResolver();
        @SuppressWarnings("StringOperationCanBeSimplified")
        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .claim("sub", new String("test")) // Wrap with new String() to test equals() vs ==
                .claim("oid", "test")
                .build();

        assertNotSame(jwtClaimsSet.getClaim("sub"), jwtClaimsSet.getClaim("oid"));
        assertEquals(UserRole.SYSTEM, resolver.resolve(jwtClaimsSet));
    }

    @Test
    public void resolve_subNotEqualsOid_returnsInternUser() {
        AzureAdUserRoleResolver resolver = new AzureAdUserRoleResolver();
        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .claim("sub", "test")
                .claim("oid", "test2")
                .build();

        assertEquals(UserRole.INTERN, resolver.resolve(jwtClaimsSet));
    }

    @Test
    public void resolve_subIsNull_throwsException() {
        AzureAdUserRoleResolver resolver = new AzureAdUserRoleResolver();
        JWTClaimsSet jwtClaimsSet = new JWTClaimsSet.Builder()
                .claim("sub", null)
                .claim("oid", "test")
                .build();

        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(jwtClaimsSet));
    }

    @Test
    public void resolve_subIsUndefined_throwsException() {
        AzureAdUserRoleResolver resolver = new AzureAdUserRoleResolver();
        JWTClaimsSet jwtClaimsSet =
                new JWTClaimsSet.Builder().claim("oid", "test").build();

        assertThrows(IllegalArgumentException.class, () -> resolver.resolve(jwtClaimsSet));
    }
}
