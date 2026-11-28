package no.nav.common.cxf;

import lombok.NoArgsConstructor;
import lombok.Setter;
import no.nav.common.auth.context.AuthContext;
import no.nav.common.auth.context.AuthContextHolderThreadLocal;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

@NoArgsConstructor
public class AuthContextRule implements BeforeEachCallback, AfterEachCallback {
    @Setter
    private AuthContext authContext;

    private AuthContext previousContext;

    public AuthContextRule(AuthContext authContext) {
        this.authContext = authContext;
    }

    @Override
    public void beforeEach(@NonNull ExtensionContext context) {
        previousContext = AuthContextHolderThreadLocal.instance().getContext().orElse(null);
        AuthContextHolderThreadLocal.instance().setContext(authContext);
    }

    @Override
    public void afterEach(@NonNull ExtensionContext context) {
        AuthContextHolderThreadLocal.instance().setContext(previousContext);
    }
}
