package org.example.notifyplatform.dtos;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NotificationMessage(
        String id,
        String tenantId,
        String channel,   // "EMAIL" | "SMS" | "PUSH" | "IN_APP"
        String to,
        String subject,
        String body
) {}
