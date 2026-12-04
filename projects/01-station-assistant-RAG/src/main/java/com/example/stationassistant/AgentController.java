package com.example.stationassistant;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    public record Question(String question) {}

    public record Answer(String answer) {}

    private final StationAssistant assistant;

    public AgentController(StationAssistant assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/ask")
    public Answer ask(@RequestBody Question request) {
        return new Answer(assistant.ask(request.question()));
    }
}
