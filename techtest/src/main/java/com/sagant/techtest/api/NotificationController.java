package com.sagant.techtest.api;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sagant.techtest.persistence.Notification;
import com.sagant.techtest.persistence.NotificationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    public ResponseEntity<NotificationAcceptedResponse> createNotification(@Valid @RequestBody NotificationRequest request) {
        // Persistir notificación en BD
        Notification notification = notificationService.create(request);

        return ResponseEntity.accepted().body(new NotificationAcceptedResponse(
                                        notification.getId(), notification.getStatus()));
    }
}
