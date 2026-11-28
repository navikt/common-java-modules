package no.nav.common.cxf;

import java.util.HashMap;
import javax.xml.namespace.QName;
import org.apache.cxf.Bus;
import org.apache.cxf.BusException;
import org.apache.cxf.binding.soap.Soap12;
import org.apache.cxf.binding.soap.SoapMessage;
import org.apache.cxf.endpoint.Client;
import org.apache.cxf.endpoint.Endpoint;
import org.apache.cxf.endpoint.EndpointException;
import org.apache.cxf.ext.logging.LoggingInInterceptor;
import org.apache.cxf.ext.logging.LoggingOutInterceptor;
import org.apache.cxf.message.Message;
import org.apache.cxf.service.model.EndpointInfo;
import org.apache.cxf.ws.addressing.WSAddressingFeature;
import org.apache.cxf.ws.policy.EndpointPolicy;
import org.apache.cxf.ws.policy.PolicyBuilder;
import org.apache.cxf.ws.policy.PolicyEngine;
import org.apache.cxf.ws.policy.attachment.reference.ReferenceResolver;
import org.apache.cxf.ws.policy.attachment.reference.RemoteReferenceResolver;
import org.apache.cxf.ws.security.SecurityConstants;
import org.apache.cxf.ws.security.trust.STSClient;
import org.apache.neethi.Policy;

public class STSConfigurationUtil {

    @SuppressWarnings("HttpUrlsUsage")
    private static final String WS_TRUST_NAMESPACE = "http://docs.oasis-open.org/ws-sx/ws-trust/200512/wsdl";

    public static void configureStsForSystemUserInFSS(Client client, StsConfig stsConfig) {
        configureSts(client, stsConfig, StsType.SYSTEM_USER_IN_FSS);
    }

    static void configureSts(Client client, StsConfig stsConfig, StsType stsType) {
        String location = stsConfig.url;
        String username = stsConfig.username;
        String password = stsConfig.password;

        if (stsType == StsType.SYSTEM_USER_IN_FSS) {
            new WSAddressingFeature().initialize(client, client.getBus());
        }

        STSClient stsClient = createBasicSTSClient(client.getBus(), location, username, password, stsType);
        client.getRequestContext().put(SecurityConstants.STS_CLIENT, stsClient);
        client.getRequestContext()
                .put(SecurityConstants.CACHE_ISSUED_TOKEN_IN_ENDPOINT, stsType.allowCachingInEndpoint());
        setEndpointPolicyReference(client, stsType);
    }

    static STSClient createBasicSTSClient(Bus bus, String location, String username, String password, StsType stsType) {
        NAVOidcSTSClient stsClient = new NAVOidcSTSClient(bus, stsType);
        stsClient.setWsdlLocation("wsdl/ws-trust-1.4-service.wsdl");
        stsClient.setServiceQName(new QName(WS_TRUST_NAMESPACE, "SecurityTokenServiceProvider"));
        stsClient.setEndpointQName(new QName(WS_TRUST_NAMESPACE, "SecurityTokenServiceSOAP"));
        stsClient.setEnableAppliesTo(false);
        stsClient.setAllowRenewing(false);

        try {
            // Endpoint must be set on clients request context
            // as the wrapping requestcontext is not available
            // when creating the client from WSDL (ref cxf-users mailinglist)
            stsClient.getClient().getRequestContext().put(Message.ENDPOINT_ADDRESS, location);
        } catch (BusException | EndpointException e) {
            throw new RuntimeException("Failed to set endpoint adress of STSClient", e);
        }

        stsClient.getOutInterceptors().add(new LoggingOutInterceptor());
        stsClient.getInInterceptors().add(new LoggingInInterceptor());

        HashMap<String, Object> properties = new HashMap<>();
        properties.put(SecurityConstants.USERNAME, username);
        properties.put(SecurityConstants.PASSWORD, password);
        stsClient.setProperties(properties);
        return stsClient;
    }

    private static void setEndpointPolicyReference(Client client, StsType stsType) {
        String uri = switch (stsType) {
            case SYSTEM_USER_IN_FSS -> "classpath:stspolicy.xml";
            case ON_BEHALF_OF_WITH_JWT -> "classpath:JwtSTSPolicy.xml";
        };
        Policy policy = resolvePolicyReference(client, uri);
        setClientEndpointPolicy(client, policy, stsType);
    }

    private static Policy resolvePolicyReference(Client client, String uri) {
        PolicyBuilder policyBuilder = client.getBus().getExtension(PolicyBuilder.class);
        ReferenceResolver resolver = new RemoteReferenceResolver("", policyBuilder);
        return resolver.resolveReference(uri);
    }

    private static void setClientEndpointPolicy(Client client, Policy policy, StsType stsType) {
        Endpoint endpoint = client.getEndpoint();
        EndpointInfo endpointInfo = endpoint.getEndpointInfo();

        PolicyEngine policyEngine = client.getBus().getExtension(PolicyEngine.class);
        SoapMessage message = stsType == StsType.ON_BEHALF_OF_WITH_JWT ? new SoapMessage(Soap12.getInstance()) : null;
        EndpointPolicy endpointPolicy = policyEngine.getClientEndpointPolicy(
                endpointInfo, stsType == StsType.SYSTEM_USER_IN_FSS ? client.getConduit() : null, message);
        policyEngine.setClientEndpointPolicy(endpointInfo, endpointPolicy.updatePolicy(policy, message));
    }
}
