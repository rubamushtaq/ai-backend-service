package com.example.stationassistant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

/**
 * The agent loop:
 * 1. Send the question and the tool list to Gemini.
 * 2. If Gemini asks for a tool, run it and send the result back.
 * 3. Repeat until Gemini answers with text, or we hit the step limit.
 */
@Service
public class AgentService {

    private static final int MAX_STEPS = 5;

    private static final String SYSTEM_PROMPT =
            "You are a back-office assistant for a police station. "
            + "Use the tools to look up data. Never invent officers or certificates. "
            + "If the tools do not have the answer, say so.";

    private final GeminiClient gemini;
    private final StationTools tools;
    private final ObjectMapper mapper;

    public AgentService(GeminiClient gemini, StationTools tools, ObjectMapper mapper) {
        this.gemini = gemini;
        this.tools = tools;
        this.mapper = mapper;
    }

    public String ask(String question) {
        ArrayNode contents = mapper.createArrayNode();
        contents.add(userTurn(mapper.createArrayNode().add(textPart(question))));

        for (int step = 0; step < MAX_STEPS; step++) {
        	System.out.println("[round " + (step + 1) + ": calling Gemini]");
            JsonNode response = gemini.generate(buildRequest(contents));

            JsonNode modelContent = response.at("/candidates/0/content");
            JsonNode parts = modelContent.get("parts");
            if (parts == null || !parts.isArray()) {
                return "No answer returned from Gemini.";
            }

            ArrayNode toolResults = mapper.createArrayNode();
            StringBuilder text = new StringBuilder();

            for (JsonNode part : parts) {
                if (part.has("functionCall")) {
                    JsonNode call = part.get("functionCall");
                    String name = call.get("name").asText();
                    JsonNode args = call.has("args") ? call.get("args") : mapper.createObjectNode();
                    System.out.println("[agent calls " + name + " " + args + "]");

                    ObjectNode wrapped = mapper.createObjectNode();
                    wrapped.set("result", tools.call(name, args));

                    ObjectNode functionResponse = mapper.createObjectNode();
                    functionResponse.put("name", name);
                    functionResponse.set("response", wrapped);

                    ObjectNode resultPart = mapper.createObjectNode();
                    resultPart.set("functionResponse", functionResponse);
                    toolResults.add(resultPart);
                } else if (part.has("text")) {
                    text.append(part.get("text").asText());
                }
            }

            // No tool requested: this is the final answer
            if (toolResults.size() == 0) {
                return text.toString();
            }

            // Tool requested: keep Gemini's turn, then add the tool results
            contents.add(modelContent);
            contents.add(userTurn(toolResults));
        }

        return "Stopped: the agent used too many steps.";
    }

    private ObjectNode buildRequest(ArrayNode contents) {
        ObjectNode body = mapper.createObjectNode();

        ObjectNode system = mapper.createObjectNode();
        system.putArray("parts").addObject().put("text", SYSTEM_PROMPT);
        body.set("systemInstruction", system);

        ArrayNode toolsWrapper = mapper.createArrayNode();
        toolsWrapper.addObject().set("functionDeclarations", tools.declarations());
        body.set("tools", toolsWrapper);

        body.set("contents", contents);
        return body;
    }

    private ObjectNode textPart(String text) {
        ObjectNode part = mapper.createObjectNode();
        part.put("text", text);
        return part;
    }

    private ObjectNode userTurn(ArrayNode parts) {
        ObjectNode turn = mapper.createObjectNode();
        turn.put("role", "user"); //put when to plain text is set
        turn.set("parts", parts); // set when child node is set
        return turn;
    }
}
/*** ObjectNode request = mapper.createObjectNode();  // {}

ObjectNode part = mapper.createObjectNode(); // {}
part.put("text", "Explain Java records"); // {"text":"Explain Java records"}

ArrayNode parts = mapper.createArrayNode(); []
parts.add(part); // [{"text":"Explain Java records"}]

ObjectNode content = mapper.createObjectNode(); {}
content.set("parts", parts); // {"parts":[{"text":"Explain Java records"}]}

ArrayNode contents = mapper.createArrayNode(); // []
contents.add(content); //[{"parts":[{"text":"Explain Java records"}]}]

request.set("contents", contents);{"contents":[{"parts":[{"text":"Explain Java records"}]}]}

String body = mapper.writeValueAsString(request);**/