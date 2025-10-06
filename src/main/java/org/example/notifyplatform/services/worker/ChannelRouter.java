package org.example.notifyplatform.services.worker;
import org.example.notifyplatform.dtos.NotificationMessage;
import org.springframework.stereotype.Service;

@Service
public class ChannelRouter {

  private final EmailSender email;
  private final SmsSender sms;
  private final PushSender push;
  private final InAppSender inapp;

  public ChannelRouter(EmailSender email, SmsSender sms, PushSender push, InAppSender inapp) {
    this.email = email;
    this.sms = sms;
    this.push = push;
    this.inapp = inapp;
  }

  public void send(NotificationMessage msg) throws Exception {
    String ch = msg.channel();
    if (ch == null) throw new IllegalArgumentException("channel is required");
    switch (ch) {
      case "EMAIL" -> email.send(msg);
      case "SMS"   -> sms.send(msg);
      case "PUSH"  -> push.send(msg);
      case "IN_APP" -> inapp.send(msg);
      default -> throw new IllegalArgumentException("Unknown channel: " + ch);
    }
  }
}