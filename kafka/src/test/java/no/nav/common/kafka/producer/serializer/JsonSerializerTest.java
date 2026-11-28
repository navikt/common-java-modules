package no.nav.common.kafka.producer.serializer;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import no.nav.common.json.JsonUtils;
import org.apache.kafka.common.utils.Bytes;
import org.junit.jupiter.api.Test;

public class JsonSerializerTest {

    @Test
    public void should_serialize_json_value() {
        try (JsonSerializer<TestData> serializer = new JsonSerializer<>()) {
            TestData testData = new TestData("test");
            assertEquals(
                    new Bytes(JsonUtils.toJson(testData).getBytes(UTF_8)),
                    new Bytes(serializer.serialize("topic", testData)));
        }
    }

    @Test
    public void should_handle_null_value() {
        try (JsonSerializer<TestData> serializer = new JsonSerializer<>()) {
            assertNull(serializer.serialize("topic", null));
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    private static class TestData {
        String test;
    }
}
