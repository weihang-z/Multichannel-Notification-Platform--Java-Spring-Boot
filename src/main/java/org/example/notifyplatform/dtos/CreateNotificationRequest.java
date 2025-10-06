package org.example.notifyplatform.dtos;

import jakarta.validation.constraints.*;

public record CreateNotificationRequest(
        @NotBlank
        @Pattern(regexp="EMAIL|SMS|PUSH|IN_APP")
        String channel,

        @NotBlank
        String to,

        @Size(max=200)
        String subject,

        @NotBlank
        String body
) {}