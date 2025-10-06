package org.example.notifyplatform.services;

import org.example.notifyplatform.dtos.CreateNotificationRequest;
import org.example.notifyplatform.entities.Notification;
import jakarta.transaction.Transactional;

import org.example.notifyplatform.entities.OutboxEvent;
import org.example.notifyplatform.entities.Tenant;
import org.example.notifyplatform.repositories.NotificationRepo;
import org.example.notifyplatform.repositories.OutboxRepo;
import org.example.notifyplatform.services.tenant.TenantContext;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class NotificationService {
  private final NotificationRepo notificationRepo;
  private final OutboxRepo outboxRepo;

  public NotificationService(NotificationRepo notificationRepo, OutboxRepo outboxRepo) {
    this.notificationRepo = notificationRepo;
    this.outboxRepo = outboxRepo;
  }

  @Transactional
  public Notification createAndEnqueue(CreateNotificationRequest req){
    String id = UUID.randomUUID().toString();
    Tenant tenant = TenantContext.get();

    Notification.Channel ch = Notification.Channel.valueOf(req.channel());
    Notification n = Notification.builder()
            .id(id)
            .tenant(tenant)
            .channel(ch)
            .recipient(req.to())
            .subject(req.subject())
            .body(req.body())
            .status(Notification.Status.QUEUED)
            .build();

    notificationRepo.save(n);

    // Outbox envelope (small JSON with the essentials for the worker)
    String payload = """
        {"id":"%s","tenantId":"%s","channel":"%s","to":"%s"}
        """.formatted(id, tenant.getId(), ch.name(), escapeJson(req.to()));

    OutboxEvent ev = OutboxEvent.builder()
            .id(UUID.randomUUID().toString())
            .tenant(tenant)
            .aggregateType("Notification")
            .aggregateId(id)
            .eventType("NotificationCreated")
            .payload(payload)
            .status(OutboxEvent.Status.PENDING)
            .attempts(0)
            .build();

    outboxRepo.save(ev);
    return n;
  }

  private static String escapeJson(String s){ return s.replace("\"","\\\""); }
}