package org.example.notifyplatform.services.webhooks;

import org.example.notifyplatform.entities.DeliveryAttempt;
import org.example.notifyplatform.entities.Notification;
import org.example.notifyplatform.repositories.DeliveryAttemptRepo;
import org.example.notifyplatform.repositories.NotificationRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationStatusService {
  private static final Logger log = LoggerFactory.getLogger(NotificationStatusService.class);

  private final NotificationRepo notifications;
  private final DeliveryAttemptRepo attempts;

  public NotificationStatusService(NotificationRepo notifications, DeliveryAttemptRepo attempts) {
    this.notifications = notifications;
    this.attempts = attempts;
  }

  @Transactional
  public void applyEvents(String tenantId, String channel, List<WebhookEventParser.ParsedEvent> events) {
    for (var e : events) {
      var opt = notifications.findById(e.notificationId());
      if (opt.isEmpty()) {
        log.warn("[WEBHOOK] notification not found id={} (tenant={})", e.notificationId(), tenantId);
        continue;
      }
      var n = opt.get();
      // Optional tenant check (keep lenient in dev):
      if (tenantId != null && !tenantId.equals(n.getTenantId())) {
        log.warn("[WEBHOOK] tenant mismatch for id={} payloadTenant={} entityTenant={}", e.notificationId(), tenantId, n.getTenantId());
      }

      String statusLower = e.status().toLowerCase();
      boolean success = isSuccess(statusLower);
      boolean failure = isFailure(statusLower);

      if (success) {
        n.setStatus(Notification.Status.SENT);
      } else if (failure) {
        n.setStatus(Notification.Status.FAILED);
      } // else leave status unchanged for intermediate events

      attempts.save(success
              ? DeliveryAttempt.success(n.getId(), channel, e.raw())
              : DeliveryAttempt.failure(n.getId(), channel, e.raw()));
    }
  }

  private static boolean isSuccess(String s) {
    // include common provider terms
    return s.contains("delivered") || s.equals("sent") || s.equals("success") || s.equals("processed") || s.equals("accepted");
  }

  private static boolean isFailure(String s) {
    return s.contains("fail") || s.contains("bounce") || s.contains("dropped") || s.contains("blocked") || s.contains("expired") || s.contains("undeliver");
  }
}
