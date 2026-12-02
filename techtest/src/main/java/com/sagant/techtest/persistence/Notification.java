package com.sagant.techtest.persistence;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.sagant.techtest.api.NotificationRequest;
import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.domain.NotificationStatus;
import com.sagant.techtest.domain.Priority;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Clase representativa de entradas de la tabla "notifications"
 * Notification
 */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id @GeneratedValue private UUID id;
    private String recipient;
    @Enumerated(EnumType.STRING) private Channel channel;
    private String subject;
    private String body;
    @Enumerated(EnumType.STRING) private Priority priority;
    @JdbcTypeCode(SqlTypes.JSON) private Map<String, String> metadata;
    private Instant createdAt;
    @Enumerated(EnumType.STRING) private NotificationStatus status;
    private int attempts;
    private Instant nextAttemptAt;
    private Instant lockedAt;
    private String lastError;

    protected Notification() {}

    /**
     * Crear una nueva notificación pendiente para insertar en la BD
     * @param request Información de la notificación
     * @return Una nueva notificación con estado PENDING, fecha de creación y 0 intentos fallidos
     */
    public static Notification pending(NotificationRequest request) {
        Notification notification = new Notification();
        notification.recipient = request.recipient();
        notification.channel = request.channel();
        notification.subject = request.subject();
        notification.body = request.body();
        notification.priority = request.priority();
        notification.metadata = request.metadata();
        notification.createdAt = Instant.now();
        notification.status = NotificationStatus.PENDING;
        notification.attempts = 0;
        return notification;
    }

    /** GETTERS AND SETTERS **/
    public UUID getId() {
        return id;
    }
    public NotificationStatus getStatus() {
        return status;
    }
}
