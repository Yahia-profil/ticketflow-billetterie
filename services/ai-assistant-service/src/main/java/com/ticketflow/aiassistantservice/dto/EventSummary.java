package com.ticketflow.aiassistantservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record EventSummary(
        Long id,
        String title,
        String city,
        Integer availableCapacity,
        String category,
        BigDecimal ticketPrice,
        Instant startsAt
) {
}
