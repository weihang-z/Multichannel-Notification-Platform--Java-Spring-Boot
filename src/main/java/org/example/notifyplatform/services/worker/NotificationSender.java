package org.example.notifyplatform.services.worker;

import org.example.notifyplatform.dtos.NotificationMessage;

public interface NotificationSender {
  void send(NotificationMessage msg) throws Exception;
}
