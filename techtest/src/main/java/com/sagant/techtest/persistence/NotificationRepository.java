package com.sagant.techtest.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /**
     * Cosnulta SQL para obtener la siguiente notificación pendiente a ser enviada de tipo LOG
     * Ordena primero por prioridad y luego por fecha de creación
     * Toma solo aquellas en STATUS Pending y que su next_attempt no sea superior a la fecha actual, 
     * considerando que esos son los casos donde debería intentar mandar una notificación.
     * @return Siguiente notificación pendiente a ser enviada de tipo LOG (devuelve solo una)
     */
    @Query(value = """
        SELECT *
        FROM notifications
        WHERE status = 'PENDING'
          AND channel IN ('LOG', 'SERVICE')
          AND (next_attempt_at IS NULL OR next_attempt_at <= now())
        ORDER BY
        CASE priority
          WHEN 'HIGH' THEN 0
          WHEN 'MEDIUM' THEN 1
          ELSE 2
        END,
        created_at
        FOR UPDATE SKIP LOCKED
        LIMIT 1
        """, 
        nativeQuery = true)
    Optional<Notification> lockNextNotification();
}
