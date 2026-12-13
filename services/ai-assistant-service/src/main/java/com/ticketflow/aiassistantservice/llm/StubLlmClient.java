package com.ticketflow.aiassistantservice.llm;

import org.springframework.stereotype.Component;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Component
@ConditionalOnProperty(name = "assistant.llm.provider", havingValue = "stub", matchIfMissing = true)
public class StubLlmClient implements LlmClient {

    @Override
    public String generateAnswer(String question, String readOnlyContext) {
        if (readOnlyContext == null || readOnlyContext.isBlank()) {
            return "No catalogue or booking information available right now for your question: " + question;
        }
        return "Read-only summary based on current data: " + readOnlyContext;
    }
}
