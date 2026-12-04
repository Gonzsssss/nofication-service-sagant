package com.sagant.techtest.dispatch.channel;

import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.persistence.Notification;

public interface NotificationChannel {

    /**
     * Retorna el canal que soporta la clase
     * @return canal soportado (LOG, SERVICE, EMAIL)
     */
    Channel supports();

    /**
     * Enviar notificación al canal soportado
     * @param notification notificación a enviar
     */
    void send(Notification notification);
}
