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

    private final AgentService agent;

    public AgentController(AgentService agent) {
        this.agent = agent;
    }

    @PostMapping("/ask")
    public Answer ask(@RequestBody Question request) {
        return new Answer(agent.ask(request.question()));
    }
}
