package com.example.stationassistant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Tools the agent can call. The data below is made-up sample data,
 * not real records. Replace it with calls to your real services later.
 */
@Component
public class StationTools {

    record Certificate(String type, String expiry) {}

    record Officer(String badge, String name, String station, List<Certificate> certificates) {}

    private final List<Officer> officers = List.of(
            new Officer("1001", "Officer A", "S5", List.of(
                    new Certificate("First Aid", "2026-12-20"),
                    new Certificate("Firearms", "2027-06-01"))),
            new Officer("1002", "Officer B", "S5", List.of(
                    new Certificate("Driving", "2026-12-15"))),
            new Officer("2001", "Officer C", "S2", List.of(
                    new Certificate("Firearms", "2027-03-10")))
    );

    private final ObjectMapper mapper;

    public StationTools(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    /** Tool descriptions/definition in the format Gemini expects. */
    public ArrayNode declarations() {
        ArrayNode list = mapper.createArrayNode(); //[]

        ObjectNode findOfficers = list.addObject(); // [{}]
        findOfficers.put("name", "find_officers_by_station"); // [{"name":"find_officers_by_station","description":"List the officers assigned to a station code such as S5."}]
        findOfficers.put("description", "List the officers assigned to a station code such as S5.");
        ObjectNode findParams = findOfficers.putObject("parameters");
        //[{"name":"find_officers_by_station","description":"List the officers assigned to a station code such as S5.","parameters":{}]
        findParams.put("type", "OBJECT");
        //[{"name":"find_officers_by_station","description":"List the officers assigned to a station code such as S5.","parameters":{type": "OBJECT"}]
        findParams.putObject("properties").putObject("station").put("type", "STRING");
      //{"name":"find_officers_by_station","description":"List the officers assigned to a station code such as S5.","parameters":{type": "OBJECT","properties":{"station":{"type":"STRING"}}}}]

        findParams.putArray("required").add("station");
        //{"name":"find_officers_by_station","description":"List the officers assigned to a station code such as S5.","parameters":{type": "OBJECT","properties":{"station":{"type":"STRING"},"required":["station"]}}}]


        ObjectNode getCerts = list.addObject();
        getCerts.put("name", "get_certificates");
        getCerts.put("description", "Get an officer's certificates and expiry dates, using the badge number.");
        ObjectNode certParams = getCerts.putObject("parameters");
        certParams.put("type", "OBJECT");
        certParams.putObject("properties").putObject("badge").put("type", "STRING");
        certParams.putArray("required").add("badge");

        return list;
    }

    /** Runs a tool by name and returns its result as JSON. */
    public JsonNode call(String name, JsonNode args) {
        return switch (name) {
            case "find_officers_by_station" -> mapper.valueToTree(officers.stream()
                    .filter(o -> o.station().equalsIgnoreCase(args.get("station").asText()))
                    .map(o -> o.name() + " (badge " + o.badge() + ")")
                    .toList());
            case "get_certificates" -> mapper.valueToTree(officers.stream()
                    .filter(o -> o.badge().equals(args.get("badge").asText()))
                    .findFirst()
                    .map(Officer::certificates)
                    .orElse(List.of()));
            default -> mapper.valueToTree("Unknown tool: " + name);
        };
    }
}

/** Templates for tool definition 
 * 
 * {
  "type": "OBJECT",
  "properties": {
    "station": {
      "type": "STRING"
    },
    "rank": {
      "type": "STRING"
    }
  },
  "required": ["station", "rank"]
}
 * 
 * 
 * **/
 