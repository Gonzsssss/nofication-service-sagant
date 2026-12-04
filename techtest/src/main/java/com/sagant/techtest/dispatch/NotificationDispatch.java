package com.sagant.techtest.dispatch;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.sagant.techtest.dispatch.channel.NotificationChannel;
import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.persistence.Notification;
import com.sagant.techtest.persistence.NotificationRepository;

import jakarta.transaction.Transactional;

@Component 
public class NotificationDispatch {

    private static final Logger log = LoggerFactory.getLogger(NotificationDispatch.class);

    private final NotificationRepository repository;
    private final Map<Channel, NotificationChannel> channels;

    // Configuración de reintentos con valores fijos definidos para la prueba
    private static final int MAX_ATTEMPTS = 3;
    private static final Duration RETRY_DELAY = Duration.ofSeconds(10);

    public NotificationDispatch(NotificationRepository notifications, List<NotificationChannel> channels) {
        this.repository = notifications;
        this.channels = channels.stream()
                                .collect(Collectors.toMap(NotificationChannel::supports, Function.identity()));
    }

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void dispatchPendingNotifications() {
        // Obtener la siguiente notificación pendiente a ser enviada de tipo LOG
        Optional<Notification> nextNotification = repository.lockNextNotification();

        // Si no hay notificaciones pendientes, salir
        if (nextNotification.isEmpty()) {
            return;
        }

        // Marcar la notificación como en progreso
        Notification notification = nextNotification.get();
        notification.markInProgress();
        repository.saveAndFlush(notification);

        // Enviar la notificación a los canales soportados
        NotificationChannel channel = channels.get(notification.getChannel());

        try {
            // Control por las dudas que no haya un canal para la notificación
            if (channel == null) {
                throw new IllegalStateException("No hay canal para " + notification.getChannel());
            }

            // Intentar enviar la notificación
            channel.send(notification);

            // Si se pudo enviar, marcar como enviada
            notification.markSent();
        } catch (Exception e) {
            // Logueamos error
            log.warn("Falló el despacho de {}", notification.getId(), e);

            // Si ocurrió un error, marcar como fallido y calcular fecha de próximo intento
            notification.markFailedAttempt(e.getMessage(), MAX_ATTEMPTS, RETRY_DELAY);
        }

        // Guardar la notificación actualizada en la base de datos
        repository.save(notification);
    }
}
