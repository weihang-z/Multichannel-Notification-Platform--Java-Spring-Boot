package org.example.notifyplatform.services.webhooks;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class ProviderSecretService {

  @Value("${app.webhooks.email.secret:}")
  private String emailProp;
  @Value("${app.webhooks.sms.secret:}")
  private String smsProp;
  @Value("${app.webhooks.push.secret:}")
  private String pushProp;

  public String getSecret(String tenantId, String channel) {
    // For now ignore tenantId; provide per-channel secret via property or env
    return switch (channel.toLowerCase()) {
      case "email" -> pick(emailProp, System.getenv("WEBHOOK_EMAIL_SECRET"));
      case "sms"   -> pick(smsProp, System.getenv("WEBHOOK_SMS_SECRET"));
      case "push"  -> pick(pushProp, System.getenv("WEBHOOK_PUSH_SECRET"));
      default      -> "";
    };
  }

  private static String pick(String a, String b) {
    if (a != null && !a.isBlank()) return a;
    return b == null ? "" : b;
  }
}