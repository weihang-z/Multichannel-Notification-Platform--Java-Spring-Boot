package org.example.notifyplatform.services.worker;

import org.example.notifyplatform.dtos.NotificationMessage;
import org.example.notifyplatform.entities.InAppMessage;
import org.example.notifyplatform.repositories.InAppMessageRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Stub implementation — persists to your in-app inbox table later. */
@Service
public class InAppSender implements NotificationSender {
  private static final Logger log = LoggerFactory.getLogger(InAppSender.class);
  private final InAppMessageRepo repo;

  public InAppSender(InAppMessageRepo repo) {
    this.repo = repo;
  }

  @Override
  public void send(NotificationMessage msg) {
    String subject = (msg.subject() == null || msg.subject().isBlank()) ? "Notification" : msg.subject();
    String body = msg.body() == null ? "" : msg.body();
    InAppMessage m = new InAppMessage(msg.tenantId(), msg.to(), subject, body);
    repo.save(m);
    log.info("[IN_APP] stored inbox message id={} tenant={} user={}", m.getId(), msg.tenantId(), msg.to());
  }
}