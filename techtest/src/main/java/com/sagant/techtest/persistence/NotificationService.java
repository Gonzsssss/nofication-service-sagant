package com.sagant.techtest.persistence;

import org.springframework.stereotype.Service;

import com.sagant.techtest.api.NotificationRequest;

@Service 
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta en BD una nueva notificación pendiente
     * @param request Información de la notificación a insertar
     * @return La notificación insertada en la BD
     */
    public Notification create(NotificationRequest request) {
        return repository.save(Notification.pending(request));
    }
    
}
