package com.sagant.techtest.dispatch.channel;

import com.sagant.techtest.api.NotificationExceptionHandler;
import java.time.Duration;

import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.sagant.techtest.dispatch.LogMessage;
import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.persistence.Notification;

@Component
public class ServiceNotificationChannel implements NotificationChannel {

    private final NotificationExceptionHandler notificationExceptionHandler;
    private final RestClient restClient;

    public ServiceNotificationChannel(RestClient.Builder builder, NotificationExceptionHandler notificationExceptionHandler) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = builder.requestFactory(factory).build();
        this.notificationExceptionHandler = notificationExceptionHandler;
    }

    @Override
    public Channel supports() {
        return Channel.SERVICE;
    }

    @Override
    public void send(Notification notification) {
        // Creamos el record con los datos de la notificación a enviar
        LogMessage message = new LogMessage(
                                    notification.getId(),
                                    notification.getRecipient(),
                                    notification.getChannel().name(),
                                    notification.getSubject(),
                                    notification.getBody(),
                                    notification.getPriority().name(),
                                    notification.getMetadata());
        
        restClient.post()
                  .uri(notification.getRecipient()) // Recipient es la URL del servicio a llamar
                  .contentType(MediaType.APPLICATION_JSON)
                  .body(message) // Cuerpo de tipo JSON con los datos de la notificación
                  .retrieve() 
                  .toBodilessEntity(); // Descartar body de respuesta, solo nos importa saber el status
    }
}
