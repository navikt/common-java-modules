package no.nav.common.kafka.consumer.util.deserializer;

import static no.nav.common.kafka.util.KafkaEnvironmentVariables.KAFKA_SCHEMA_REGISTRY;
import static no.nav.common.kafka.util.KafkaEnvironmentVariables.KAFKA_SCHEMA_REGISTRY_PASSWORD;
import static no.nav.common.kafka.util.KafkaEnvironmentVariables.KAFKA_SCHEMA_REGISTRY_USER;
import static no.nav.common.utils.EnvironmentUtils.getRequiredProperty;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.common.serialization.Deserializer;
import org.apache.kafka.common.serialization.DoubleDeserializer;
import org.apache.kafka.common.serialization.FloatDeserializer;
import org.apache.kafka.common.serialization.IntegerDeserializer;
import org.apache.kafka.common.serialization.LongDeserializer;
import org.apache.kafka.common.serialization.ShortDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.UUIDDeserializer;

@SuppressWarnings("ALL")
public class Deserializers {

    public static Deserializer<String> stringDeserializer() {
        return new StringDeserializer();
    }

    public static Deserializer<Long> longDeserializer() {
        return new LongDeserializer();
    }

    public static Deserializer<Short> shortDeserializer() {
        return new ShortDeserializer();
    }

    public static Deserializer<Double> doubleDeserializer() {
        return new DoubleDeserializer();
    }

    public static Deserializer<Float> floatDeserializer() {
        return new FloatDeserializer();
    }

    public static Deserializer<Integer> integerDeserializer() {
        return new IntegerDeserializer();
    }

    public static Deserializer<UUID> uuidDeserializer() {
        return new UUIDDeserializer();
    }

    public static <T> Deserializer<T> jsonDeserializer(Class<T> jsonClass) {
        return new JsonObjectDeserializer<>(jsonClass);
    }

    public static <T> Deserializer<List<T>> jsonArrayDeserializer(Class<T> jsonClass) {
        return new JsonArrayDeserializer<>(jsonClass);
    }

    public static <T> Deserializer<T> onPremAvroDeserializer(String schemaRegistryUrl) {
        return new AvroDeserializer<>(schemaRegistryUrl);
    }

    public static <T> Deserializer<T> onPremAvroDeserializer(String schemaRegistryUrl, Map<String, ?> props) {
        return new AvroDeserializer<>(schemaRegistryUrl, props);
    }

    public static <T> Deserializer<T> aivenAvroDeserializer() {
        String schemaRegistryUrl = getRequiredProperty(KAFKA_SCHEMA_REGISTRY);
        String username = getRequiredProperty(KAFKA_SCHEMA_REGISTRY_USER);
        String password = getRequiredProperty(KAFKA_SCHEMA_REGISTRY_PASSWORD);

        return new AvroDeserializer<>(schemaRegistryUrl, username, password);
    }
}
