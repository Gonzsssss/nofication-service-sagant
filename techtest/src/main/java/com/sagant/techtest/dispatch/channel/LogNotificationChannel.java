package com.sagant.techtest.dispatch.channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.sagant.techtest.dispatch.LogMessage;
import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.persistence.Notification;

import tools.jackson.databind.json.JsonMapper;

@Component
public class LogNotificationChannel implements NotificationChannel {

    private static final Logger log = LoggerFactory.getLogger(LogNotificationChannel.class);

    private final JsonMapper jsonMapper;

    public LogNotificationChannel(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Channel supports() {
        return Channel.LOG;
    }

    @Override
    public void send(Notification notification) {
        // Generar mensaje de Log (creamos clase LogMessage para generar el mensaje con la info de la notificación)
        LogMessage message = new LogMessage(
                                    notification.getId(),
                                    notification.getRecipient(),
                                    notification.getChannel().name(),
                                    notification.getSubject(),
                                    notification.getBody(),
                                    notification.getPriority().name(),
                                    notification.getMetadata());

        // Imprimir mensaje en Log
        log.info(jsonMapper.writeValueAsString(message));
    }
}
