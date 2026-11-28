package no.nav.common.cxf;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamWriter;
import org.apache.cxf.Bus;
import org.apache.cxf.BusFactory;
import org.apache.cxf.binding.soap.Soap12;
import org.apache.cxf.binding.soap.SoapMessage;
import org.apache.cxf.endpoint.Client;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.jaxws.JaxWsProxyFactoryBean;
import org.apache.cxf.message.Message;
import org.apache.cxf.transport.Conduit;
import org.apache.cxf.ws.addressing.MAPAggregator;
import org.apache.cxf.ws.policy.EndpointPolicy;
import org.apache.cxf.ws.policy.PolicyEngine;
import org.apache.cxf.ws.security.SecurityConstants;
import org.apache.neethi.Policy;
import org.apache.servicemix.examples.cxf.HelloWorld;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedConstruction;

class STSConfigurationUtilTest {
    private Bus bus;
    // Proxyen må holdes i live, ellers kan CXF lukke klienten under testen.
    @SuppressWarnings("FieldCanBeLocal")
    private Object serviceProxy;

    private Client originalClient;
    private Client client;
    private Conduit clientConduit;
    private PolicyEngine policyEngine;
    private EndpointPolicy originalPolicy;
    private EndpointPolicy updatedPolicy;

    @BeforeEach
    void setUp() {
        bus = BusFactory.newInstance().createBus();
        JaxWsProxyFactoryBean factory = new JaxWsProxyFactoryBean();
        factory.setBus(bus);
        factory.setServiceClass(HelloWorld.class);
        factory.setAddress("https://localhost/tjeneste");
        serviceProxy = factory.create();
        originalClient = ClientProxy.getClient(serviceProxy);
        client = spy(originalClient);
        clientConduit = mock(Conduit.class);
        doReturn(clientConduit).when(client).getConduit();

        policyEngine = mock(PolicyEngine.class);
        originalPolicy = mock(EndpointPolicy.class);
        updatedPolicy = mock(EndpointPolicy.class);
        bus.setExtension(policyEngine, PolicyEngine.class);
        when(policyEngine.getClientEndpointPolicy(eq(client.getEndpoint().getEndpointInfo()), any(), any()))
                .thenReturn(originalPolicy);
        when(originalPolicy.updatePolicy(any(Policy.class), any())).thenReturn(updatedPolicy);
    }

    @AfterEach
    void tearDown() {
        try {
            if (originalClient != null) {
                originalClient.destroy();
            }
        } finally {
            if (bus != null) {
                bus.shutdown(true);
            }
        }
    }

    @Test
    void skal_bevare_oppsettet_for_systembruker() throws Exception {
        verifiserOppsett(StsType.SYSTEM_USER_IN_FSS);
    }

    @Test
    void skal_bevare_oppsettet_for_jwt() throws Exception {
        verifiserOppsett(StsType.ON_BEHALF_OF_WITH_JWT);
    }

    private void verifiserOppsett(StsType stsType) throws Exception {
        StsConfig config = StsConfig.builder()
                .url("https://localhost/sts")
                .username("testbruker")
                .password("testpassord")
                .build();

        assertThat(client.getOutInterceptors()).noneMatch(MAPAggregator.class::isInstance);

        try (MockedConstruction<NAVOidcSTSClient> construction =
                mockConstruction(NAVOidcSTSClient.class, (stsClient, context) -> {
                    assertThat(context.arguments()).hasSize(2);
                    assertThat(context.arguments().get(0)).isSameAs(bus);
                    assertThat(context.arguments().get(1)).isSameAs(stsType);
                    Client stsEndpoint = mock(Client.class);
                    when(stsEndpoint.getRequestContext()).thenReturn(new HashMap<>());
                    when(stsClient.getClient()).thenReturn(stsEndpoint);
                    when(stsClient.getOutInterceptors()).thenReturn(new ArrayList<>());
                    when(stsClient.getInInterceptors()).thenReturn(new ArrayList<>());
                })) {
            if (stsType == StsType.SYSTEM_USER_IN_FSS) {
                STSConfigurationUtil.configureStsForSystemUserInFSS(client, config);
            } else {
                OidcClientWrapper.configureStsForOnBehalfOfWithJWT(client, config);
            }

            assertThat(construction.constructed()).hasSize(1);
            NAVOidcSTSClient stsClient = construction.constructed().getFirst();
            assertThat(client.getRequestContext().get(SecurityConstants.STS_CLIENT))
                    .isSameAs(stsClient);
            verify(stsClient).setWsdlLocation("wsdl/ws-trust-1.4-service.wsdl");
            verify(stsClient).setEnableAppliesTo(false);
            verify(stsClient).setAllowRenewing(false);
            verify(stsClient)
                    .setProperties(Map.of(
                            SecurityConstants.USERNAME, config.username,
                            SecurityConstants.PASSWORD, config.password));
        }

        ArgumentCaptor<Conduit> conduit = ArgumentCaptor.forClass(Conduit.class);
        ArgumentCaptor<Message> message = ArgumentCaptor.forClass(Message.class);
        verify(policyEngine)
                .getClientEndpointPolicy(
                        same(client.getEndpoint().getEndpointInfo()), conduit.capture(), message.capture());
        ArgumentCaptor<Policy> policy = ArgumentCaptor.forClass(Policy.class);
        verify(originalPolicy).updatePolicy(policy.capture(), same(message.getValue()));
        verify(policyEngine).setClientEndpointPolicy(same(client.getEndpoint().getEndpointInfo()), same(updatedPolicy));

        StringWriter serializedPolicy = new StringWriter();
        XMLStreamWriter writer = XMLOutputFactory.newFactory().createXMLStreamWriter(serializedPolicy);
        try {
            policy.getValue().serialize(writer);
            writer.flush();
        } finally {
            writer.close();
        }

        if (stsType == StsType.SYSTEM_USER_IN_FSS) {
            assertThat(client.getRequestContext().get(SecurityConstants.CACHE_ISSUED_TOKEN_IN_ENDPOINT))
                    .isEqualTo(true);
            assertThat(conduit.getValue()).isSameAs(clientConduit);
            assertThat(message.getValue()).isNull();
            assertThat(serializedPolicy.toString()).doesNotContain("SecondaryParameters");
            assertThat(client.getOutInterceptors()).anyMatch(MAPAggregator.class::isInstance);
        } else {
            assertThat(client.getRequestContext().get(SecurityConstants.CACHE_ISSUED_TOKEN_IN_ENDPOINT))
                    .isEqualTo(false);
            assertThat(conduit.getValue()).isNull();
            assertThat(message.getValue())
                    .isInstanceOfSatisfying(
                            SoapMessage.class,
                            soapMessage -> assertThat(soapMessage.getVersion()).isSameAs(Soap12.getInstance()));
            assertThat(serializedPolicy.toString()).contains("SecondaryParameters");
            assertThat(client.getOutInterceptors()).noneMatch(MAPAggregator.class::isInstance);
            verify(client, never()).getConduit();
        }
    }
}
