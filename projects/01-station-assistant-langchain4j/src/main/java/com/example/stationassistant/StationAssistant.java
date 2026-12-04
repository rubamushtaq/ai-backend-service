package com.example.stationassistant;

import dev.langchain4j.service.SystemMessage;

/**
 * The agent's contract. LangChain4j builds a working implementation of this
 * interface. It sends the question to the model, runs the tools the model
 * requests, and returns the final text.
 */
public interface StationAssistant {

    @SystemMessage("You are a back-office assistant for a police station. "
            + "Use the tools to look up data. Never invent officers or certificates. "
            + "If the tools do not have the answer, say so.")
    String ask(String question);
}
