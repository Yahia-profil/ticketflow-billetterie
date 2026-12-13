package com.ticketflow.aiassistantservice;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import com.ticketflow.aiassistantservice.client.ReadOnlyCatalogueBookingClient;
import com.ticketflow.aiassistantservice.dto.EventPageResponse;
import com.ticketflow.aiassistantservice.dto.EventSummary;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "assistant.enabled=true", "assistant.llm.provider=ollama",
        "spring.ai.model.chat=ollama", "spring.ai.ollama.chat.model=test-model"
})
@AutoConfigureMockMvc
class SpringAiAssistantTest {

    private static final AtomicReference<String> requestBody = new AtomicReference<>();
    private static HttpServer modelServer;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReadOnlyCatalogueBookingClient catalogue;

    @DynamicPropertySource
    static void modelEndpoint(DynamicPropertyRegistry registry) throws IOException {
        modelServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        modelServer.createContext("/api/chat", exchange -> {
            try (exchange) {
                requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                byte[] reply = """
                        {"model":"test-model","created_at":"2026-01-01T00:00:00Z",
                         "message":{"role":"assistant","content":"Jazz Night est à Casablanca."},
                         "done":true,"done_reason":"stop"}
                        """.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, reply.length);
                exchange.getResponseBody().write(reply);
            }
        });
        modelServer.start();
        registry.add("spring.ai.ollama.base-url",
                () -> "http://127.0.0.1:" + modelServer.getAddress().getPort());
    }

    @AfterAll
    static void stopModelServer() {
        if (modelServer != null) {
            modelServer.stop(0);
        }
    }

    @Test
    void answersThroughSpringAiWithPublicCatalogueContext() throws Exception {
        when(catalogue.fetchEventsPage(0, 20)).thenReturn(
                new EventPageResponse(List.of(new EventSummary(1L, "Jazz Night", "Casablanca", 45,
                        "Musique", null, null)), 0, 20, 1, 1, true));

        mvc.perform(post("/api/assistant/ask").contentType(APPLICATION_JSON)
                        .content("{\"question\":\"Quels concerts à Casablanca ?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Jazz Night est à Casablanca."));

        assertThat(requestBody.get()).contains("test-model", "Jazz Night", "Quels concerts", "Catalogue public");
    }
}
