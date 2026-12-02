package com.sagant.techtest.api;

import java.util.UUID;

import com.sagant.techtest.domain.NotificationStatus;

public record NotificationAcceptedResponse(UUID id, NotificationStatus status) {}
