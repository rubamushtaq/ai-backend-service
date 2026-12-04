package com.example.stationassistant.rag;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Answers questions from the procedures manual: POST /api/rag/ask */
@RestController
@RequestMapping("/api/rag")
public class RagController {

    public record Question(String question) {}

    public record Answer(String answer) {}

    private final PolicyAssistant assistant;

    public RagController(PolicyAssistant assistant) {
        this.assistant = assistant;
    }

    @PostMapping("/ask")
    public Answer ask(@RequestBody Question request) {
        return new Answer(assistant.ask(request.question()));
    }
}
