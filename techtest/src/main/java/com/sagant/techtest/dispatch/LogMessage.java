package com.sagant.techtest.dispatch;

import java.util.Map;
import java.util.UUID;

public record LogMessage(UUID id, String recipient, String channel, String subject, String body, String priority, Map<String, String> metadata) {

}
