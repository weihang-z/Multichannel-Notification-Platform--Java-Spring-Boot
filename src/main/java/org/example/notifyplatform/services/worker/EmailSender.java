package org.example.notifyplatform.services.worker;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.example.notifyplatform.dtos.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@Service
public class EmailSender implements NotificationSender {
  private static final Logger log = LoggerFactory.getLogger(EmailSender.class);
  private final ObjectMapper mapper;
  private final HttpClient http;

  private final String sendgridApiKey;
  private final String fromAddress;

  public EmailSender(
          ObjectMapper mapper,
          @Value("${app.providers.sendgrid.apiKey:}") String sgKeyProp,
          @Value("${app.providers.sendgrid.from:noreply@example.com}") String fromProp
  ) {
    this.mapper = mapper;
    this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    String envKey = System.getenv().getOrDefault("SENDGRID_API_KEY", "");
    this.sendgridApiKey = (sgKeyProp != null && !sgKeyProp.isBlank()) ? sgKeyProp : envKey;
    this.fromAddress = fromProp;
  }

  @Override
  public void send(NotificationMessage msg) throws Exception {
    if (sendgridApiKey == null || sendgridApiKey.isBlank()) {
      // Dev fallback
      log.info("[EMAIL-DEV] to={} subject='{}' id={}", msg.to(), safe(msg.subject()), msg.id());
      return;
    }

    String subject = (msg.subject() == null || msg.subject().isBlank()) ? "Notification" : msg.subject();
    String body = msg.body() == null ? "" : msg.body();

    Map<String, Object> payload = Map.of(
            "personalizations", new Object[] { Map.of("to", new Object[] { Map.of("email", msg.to()) }) },
            "from", Map.of("email", fromAddress),
            "subject", subject,
            "content", new Object[] { Map.of("type", "text/plain", "value", body) }
    );

    byte[] json = mapper.writeValueAsBytes(payload);

    HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://api.sendgrid.com/v3/mail/send"))
            .timeout(Duration.ofSeconds(15))
            .header("Authorization", "Bearer " + sendgridApiKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofByteArray(json))
            .build();

    HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    int code = resp.statusCode();

    // SendGrid returns 202 on success
    if (code != 202) {
      throw new RuntimeException("SendGrid failed: HTTP " + code + " body=" + resp.body());
    }

    log.info("[EMAIL] sent via SendGrid to={} subject='{}' id={}", msg.to(), subject, msg.id());
  }

  private static String safe(String s){ return s == null ? "" : s; }

}
