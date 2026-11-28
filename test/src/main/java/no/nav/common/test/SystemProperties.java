package no.nav.common.test;

import static org.apache.commons.io.IOUtils.closeQuietly;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Properties;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class SystemProperties {

    public static void setTemporaryProperty(String name, String value, Runnable runnable) {
        String originalProperty = System.getProperty(name);
        try {
            if (value != null) {
                System.setProperty(name, value);
            } else {
                System.clearProperty(name);
            }

            log.info("{} = {}", name, value);
            runnable.run();
        } finally {
            if (originalProperty != null) {
                System.setProperty(name, originalProperty);
            } else {
                System.clearProperty(name);
            }
        }
    }

    public static void setFrom(String resource) {
        InputStream propsResource = SystemProperties.class.getClassLoader().getResourceAsStream(resource);
        if (propsResource == null) {
            throw new NotFound(resource);
        }
        setFrom(propsResource);
        closeQuietly(propsResource);
    }

    public static void setFrom(InputStream input) {
        Properties props = new Properties();
        try {
            props.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Kunne ikke lese properties", e);
        }
        Properties target = System.getProperties();
        for (String name : new HashSet<>(props.stringPropertyNames())) {
            String value = props.getProperty(name);
            if (target.containsKey(name)) {
                log.warn("Old value '{}' is replaced with", target.getProperty(name));
                log.warn("{} = {}", name, value);
            } else {
                log.info("Setting {} = '{}'", name, value);
            }
            target.setProperty(name, value);
        }
    }

    public static final class NotFound extends RuntimeException {
        private NotFound(String resourceName) {
            super(resourceName + " not found");
        }
    }

    private SystemProperties() {}
}
