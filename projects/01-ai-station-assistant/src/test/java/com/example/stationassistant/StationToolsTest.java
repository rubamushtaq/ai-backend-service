package com.example.stationassistant;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests the tools without calling Gemini, so they run for free. */
class StationToolsTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final StationTools tools = new StationTools(mapper);

    @Test
    void findsTwoOfficersAtS5() {
        ObjectNode args = mapper.createObjectNode().put("station", "S5");
        assertEquals(2, tools.call("find_officers_by_station", args).size());
    }

    @Test
    void returnsTwoCertificatesForBadge1001() {
        ObjectNode args = mapper.createObjectNode().put("badge", "1001");
        assertEquals(2, tools.call("get_certificates", args).size());
    }
}
