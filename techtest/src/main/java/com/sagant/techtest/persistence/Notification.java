package com.sagant.techtest.persistence;

import java.time.Duration;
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

    public String getRecipient() {
        return recipient;
    }

    public Channel getChannel() {
        return channel;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public Priority getPriority() {
        return priority;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }
    
    public String getLastError() {
        return lastError;
    }

    /**
     * Marcar la notificación como en progreso
     */
    public void markInProgress() {
        this.status = NotificationStatus.IN_PROGRESS;
        this.lockedAt = Instant.now();
    }

    /**
     * Marcar la notificación como enviada
     */
    public void markSent() {
        this.status = NotificationStatus.SENT;
        this.lockedAt = null;
        this.lastError = null;
    }

    /**
     * Marca la notificación como "envío fallido", aumentando el contador de intentos, actualizando el último error
     * y la fecha de próximo intento.
     * @param error El error que ocurrió
     * @param maxAttempts El número máximo de intentos permitidos
     * @param delay La duración del retraso antes de intentar nuevamente
     */
    public void markFailedAttempt(String error, int maxAttempts, Duration delay) {
        this.attempts++; // Aumentar en 1 la cantidad de intentos fallidos
        this.lastError = error; // Actualizar el último error
        this.lockedAt = null; // Liberar la notificación para que pueda ser reclamada nuevamente

        // Chequear cantidad máxima de intentos fallidos
        if (this.attempts >= maxAttempts) {
            // Si se alcanzó el límite de intentos, marcar como fallida y ya no hay fecha de reintento
            this.status = NotificationStatus.FAILED;
            this.nextAttemptAt = null;
        } else {
            // Si aún quedan reintentos, volver a PENDING y calcular fecha de siguiente intento en base al delay
            this.status = NotificationStatus.PENDING;
            this.nextAttemptAt = Instant.now().plus(delay);
        }
    }
}
