package no.nav.common.metrics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class InfluxUtilsTest {
    private String metricName;
    private Map<String, String> tags;
    private Map<String, Object> values;
    private long timeStamp;

    @BeforeEach
    public void setUp() {
        // LinkedHashMap to preserve the order of the values when testing. We want this, so that
        // the strings created by createLineProtocolPayload always have the values in a constistent order.
        metricName = "metric";
        tags = new LinkedHashMap<>();
        values = new LinkedHashMap<>();
        timeStamp = 1111;
    }

    @Test
    public void lineProtocolFormatIsCreatedCorrectly() {
        tags.put("tag", "something");
        values.put("value", 0);

        String payload = InfluxUtils.createInfluxLineProtocolPayload(metricName, tags, values, timeStamp);

        assertEquals("metric,tag=something value=0 1111", payload);
    }

    @Test
    public void multipleTagsInLineProtocolPayloadAreCSVFormatted() {
        tags.put("tag1", "1");
        tags.put("tag2", "2");
        tags.put("tag3", "3");
        values.put("value", 0);

        String payload = InfluxUtils.createInfluxLineProtocolPayload(metricName, tags, values, timeStamp);

        assertEquals("metric,tag1=1,tag2=2,tag3=3 value=0 1111", payload);
    }

    @Test
    public void multipleValuesInLineProtocolPayloadAreCSVFormatted() {
        tags.put("tag", "something");
        values.put("value1", 1);
        values.put("value2", 2);
        values.put("value3", 3);

        String payload = InfluxUtils.createInfluxLineProtocolPayload(metricName, tags, values, timeStamp);

        assertEquals("metric,tag=something value1=1,value2=2,value3=3 1111", payload);
    }

    @Test
    public void enumValuesAreFormattedAsStrings() {
        tags.put("tag", "something");
        values.put("value1", TestEnum.ABC);
        values.put("value2", TestEnum.DEF);

        String payload = InfluxUtils.createInfluxLineProtocolPayload(metricName, tags, values, timeStamp);

        assertEquals("metric,tag=something value1=\"ABC\",value2=\"DEF\" 1111", payload);
    }

    @Test
    public void objectValuesAreFormattedAsStrings() {
        tags.put("tag", "something");
        values.put("value1", new TestObject());
        values.put("value2", new TestObject());

        String payload = InfluxUtils.createInfluxLineProtocolPayload(metricName, tags, values, timeStamp);

        assertEquals(
                "metric,tag=something value1=\"test object formatted\",value2=\"test object formatted\" 1111", payload);
    }

    @Test
    public void lineProtocolPayloadHasQuotationMarksOnStringValues() {
        tags.put("tag", "something");
        values.put("value1", "0");
        values.put("value2", 0);

        String payload = InfluxUtils.createInfluxLineProtocolPayload(metricName, tags, values, timeStamp);

        assertEquals("metric,tag=something value1=\"0\",value2=0 1111", payload);
    }

    private enum TestEnum {
        ABC,
        DEF
    }

    private static class TestObject {

        @Override
        public String toString() {
            return "test object formatted";
        }
    }
}
