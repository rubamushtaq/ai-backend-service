package com.example.stationassistant;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests the tools directly, without calling Gemini, so they run for free. */
class StationToolsTest {

    private final StationTools tools = new StationTools();

    @Test
    void findsTwoOfficersAtS5() {
        assertEquals(2, tools.findOfficersByStation("S5").size());
    }

    @Test
    void returnsTwoCertificatesForBadge1001() {
        assertEquals(2, tools.getCertificates("1001").size());
    }
}
