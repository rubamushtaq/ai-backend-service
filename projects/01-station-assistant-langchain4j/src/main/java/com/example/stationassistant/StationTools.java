package com.example.stationassistant;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Tools the agent can call. LangChain4j reads the @Tool and @P annotations
 * and builds the tool descriptions for the model. The data is made-up sample
 * data, not real records.
 */
@Component
public class StationTools {

    public record Certificate(String type, String expiry) {}

    public record Officer(String badge, String name, String station, List<Certificate> certificates) {}

    private final List<Officer> officers = List.of(
            new Officer("1001", "Officer A", "S5", List.of(
                    new Certificate("First Aid", "2026-12-20"),
                    new Certificate("Firearms", "2027-06-01"))),
            new Officer("1002", "Officer B", "S5", List.of(
                    new Certificate("Driving", "2026-12-15"))),
            new Officer("2001", "Officer C", "S2", List.of(
                    new Certificate("Firearms", "2027-03-10")))
    );

    @Tool("List the officers assigned to a station code such as S5.")
    public List<String> findOfficersByStation(@P("station code, e.g. S5") String station) {
        System.out.println("[tool] findOfficersByStation " + station);
        return officers.stream()
                .filter(o -> o.station().equalsIgnoreCase(station))
                .map(o -> o.name() + " (badge " + o.badge() + ")")
                .toList();
    }

    @Tool("Get an officer's certificates and expiry dates, using the badge number.")
    public List<Certificate> getCertificates(@P("officer badge number") String badge) {
        System.out.println("[tool] getCertificates " + badge);
        return officers.stream()
                .filter(o -> o.badge().equals(badge))
                .findFirst()
                .map(Officer::certificates)
                .orElse(List.of());
    }
}
