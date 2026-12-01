package com.sagant.techtest.api;

import java.util.Map;

import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.domain.Priority;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record NotificationRequest(
    @NotBlank(message = "Recipient es un campo requerido")
    String recipient,

    @NotNull(message = "Channel es un campo requerido")
    Channel channel,

    @NotBlank(message = "Subject es un campo requerido")
    String subject,

    @NotBlank(message = "Body es un campo requerido")
    String body,

    @NotNull(message = "Priority es un campo requerido")
    Priority  priority,

    Map<String, String> metadata
){}
