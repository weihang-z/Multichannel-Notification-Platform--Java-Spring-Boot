package org.example.notifyplatform.controllers;

import org.example.notifyplatform.dtos.CreateNotificationRequest;
import org.example.notifyplatform.dtos.CreateNotificationResponse;
import org.example.notifyplatform.entities.Notification;

import jakarta.validation.Valid;

import org.example.notifyplatform.services.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

  private final NotificationService service;
  public NotificationController(NotificationService service) { this.service = service; }

  @PostMapping
  public ResponseEntity<CreateNotificationResponse> create(@Valid @RequestBody CreateNotificationRequest req) {
    // If idempotency hits, the filter will short-circuit before we get here.
    Notification n = service.createAndEnqueue(req);
    return ResponseEntity.accepted()
            .body(new CreateNotificationResponse(n.getId(), n.getStatus().name()));
  }
}