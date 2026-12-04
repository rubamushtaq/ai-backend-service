package com.example.stationassistant.rag;

import dev.langchain4j.service.SystemMessage;

/**
 * An assistant that answers from the procedures manual.
 * LangChain4j finds the relevant passages and adds them to each question,
 * so this interface only needs the question.
 */
public interface PolicyAssistant {

    @SystemMessage("You answer questions about station procedures. "
            + "Use only the policy excerpts provided with each question. "
            + "If the excerpts do not contain the answer, say you do not know. "
            + "Name the policy section you used.")
    String ask(String question);
}
