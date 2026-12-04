package com.sagant.techtest.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.sagant.techtest.api.NotificationRequest;
import com.sagant.techtest.dispatch.NotificationDispatch;
import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.domain.NotificationStatus;
import com.sagant.techtest.domain.Priority;
import com.sagant.techtest.persistence.Notification;

public class NotificationRetryTest {

    @Test
    void failedAttemtsAndReties() {
        // Creo una notificación dummy para usar en los tests
        Notification notification = Notification.pending(
            new NotificationRequest(
                "user@example.com",
                Channel.LOG,
                "Validación de Reintentos",
                "Notificación para tests unitarios",
                Priority.HIGH,
                Map.of("origen", "tests unitarios")
            )
        );

        // TESTS PARTE 1 - Marcar primer fallo
        String firstErrorMessage = "primer fallo prueba unitaria";
        notification.markFailedAttempt(
            firstErrorMessage,
            NotificationDispatch.MAX_ATTEMPTS, 
            NotificationDispatch.RETRY_DELAY
        );

        // Verificar que luego de marcar el primer fallo, los valores son correctos

        // Intentos haya pasado a 1 (primer fallo)
        assertEquals(1, notification.getAttempts());

        // La Notificación haya vuelto a estado PENDING
        assertEquals(NotificationStatus.PENDING, notification.getStatus());

        // Se haya actualizado el mensaje de error al del primer fallo
        assertEquals(firstErrorMessage, notification.getLastError());

        // Se haya generado una fecha de próximo intento
        assertNotNull(notification.getNextAttemptAt());


        // TESTS PARTE 2 - Segundo fallo
        String secondErrorMessage = "segundo fallo prueba unitaria";
        notification.markFailedAttempt(
            secondErrorMessage,
            NotificationDispatch.MAX_ATTEMPTS, 
            NotificationDispatch.RETRY_DELAY
        );

        // Verificar que luego de marcar el segundo fallo, los valores son correctos

        // Intentos haya pasado a 2 (segundo fallo)
        assertEquals(2, notification.getAttempts());

        // La Notificación haya vuelto a estado PENDING
        assertEquals(NotificationStatus.PENDING, notification.getStatus());

        // Se haya actualizado el mensaje de error al del segundo fallo
        assertEquals(secondErrorMessage, notification.getLastError());

        // Se haya generado una fecha de próximo intento
        assertNotNull(notification.getNextAttemptAt());


        // TESTS PARTE 3 - Tercer fallo
        String thirdErrorMessage = "tercer fallo prueba unitaria";
        notification.markFailedAttempt(
            thirdErrorMessage,
            NotificationDispatch.MAX_ATTEMPTS, 
            NotificationDispatch.RETRY_DELAY
        );

        // Verificar que luego de marcar el tercer fallo, los valores son correctos

        // Intentos haya pasado a 3 (tercer fallo)
        assertEquals(3, notification.getAttempts());

        // Ahora la notificación llegó al máximo de intentos permitidos, por lo que pasa a FAILED
        assertEquals(NotificationStatus.FAILED, notification.getStatus());

        // Se haya actualizado el mensaje de error al del tercer fallo
        assertEquals(thirdErrorMessage, notification.getLastError());

        // Ya no hay más reintentos, cuando pasa a FAILED la fecha de próximo intento es null, validarlo
        assertNull(notification.getNextAttemptAt());
    }

}
