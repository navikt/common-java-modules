package no.nav.common.cxf;

import static java.lang.System.getProperty;
import static java.util.Optional.ofNullable;

import jakarta.xml.ws.BindingProvider;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.apache.cxf.configuration.jsse.TLSClientParameters;
import org.apache.cxf.endpoint.Client;
import org.apache.cxf.frontend.ClientProxy;
import org.apache.cxf.transport.http.HTTPConduit;

class CXFClientInvocationHandler<T> implements InvocationHandler {

    private final InvocationHandler invocationHandler;

    CXFClientInvocationHandler(CXFClient<T> cxfClient) {
        this.invocationHandler = handler(cxfClient);
    }

    @Override
    public Object invoke(Object o, Method method, Object[] objects) throws Throwable {
        if (method.getDeclaringClass() == Object.class) {
            return method.invoke(this, objects);
        }

        try {
            return invocationHandler.invoke(o, method, objects);
        } catch (InvocationTargetException ite) {
            throw unwrapToExpectedExceptionForTheConsumer(ite);
        }
    }

    private Throwable unwrapToExpectedExceptionForTheConsumer(InvocationTargetException ite) {
        return ite.getCause();
    }

    private InvocationHandler handler(CXFClient<T> cxfClient) {
        return switch (cxfClient.stsMode) {
            case NO_STS -> noSts(cxfClient);
            case SYSTEM_USER -> systemUserSts(cxfClient);
            case SUBJECT -> subjectSts(cxfClient);
        };
    }

    private InvocationHandler noSts(CXFClient<T> cxfClient) {
        return invocationHandler(newPort(cxfClient).port);
    }

    private InvocationHandler systemUserSts(CXFClient<T> cxfClient) {
        PortAndClient<T> port = newPort(cxfClient);
        STSConfigurationUtil.configureStsForSystemUserInFSS(port.client, cxfClient.stsConfig);
        return invocationHandler(port.port);
    }

    private InvocationHandler subjectSts(CXFClient<T> cxfClient) {
        PortAndClient<T> oidcClient = newPort(cxfClient);
        OidcClientWrapper.configureStsForOnBehalfOfWithJWT(oidcClient.client, cxfClient.stsConfig);

        SubjectClients<T> subjectClients = new SubjectClients<>(oidcClient);

        return (proxyInstance, method, args) -> method.invoke(resolveSubjectPort(subjectClients), args);
    }

    private T resolveSubjectPort(SubjectClients<T> subjectClients) {
        return subjectClients.oidcClient.port;
    }

    private InvocationHandler invocationHandler(T port) {
        return (proxyInstance, method, args) -> {
            try {
                return method.invoke(port, args);
            } catch (InvocationTargetException e) {
                throw e.getTargetException();
            }
        };
    }

    private PortAndClient<T> newPort(CXFClient<T> cxfClient) {
        T port = cxfClient.factoryBean.create(cxfClient.serviceClass);
        ((BindingProvider) port).getBinding().setHandlerChain(cxfClient.handlerChain);
        Client client = ClientProxy.getClient(port);
        disableCNCheckIfConfigured(client);
        return new PortAndClient<>(port, client);
    }

    private static void disableCNCheckIfConfigured(Client client) {
        HTTPConduit httpConduit = (HTTPConduit) client.getConduit();
        TLSClientParameters tlsClientParameters =
                ofNullable(httpConduit.getTlsClientParameters()).orElseGet(TLSClientParameters::new);
        if (Boolean.parseBoolean(getProperty("disable.ssl.cn.check", "false"))) {
            tlsClientParameters.setDisableCNCheck(true);
        }
        httpConduit.setTlsClientParameters(tlsClientParameters);
    }

    private record PortAndClient<T>(T port, Client client) {}

    private record SubjectClients<T>(PortAndClient<T> oidcClient) {}
}
