package org.example.notifyplatform.services.worker;

import org.example.notifyplatform.dtos.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@Service
public class PushSender implements NotificationSender {
  private static final Logger log = LoggerFactory.getLogger(PushSender.class);
  private final ObjectMapper mapper;
  private final HttpClient http;

  private final String serverKey;

  public PushSender(
          ObjectMapper mapper,
          @Value("${app.providers.fcm.serverKey:}") String keyProp
  ) {
    this.mapper = mapper;
    this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    String env = System.getenv().getOrDefault("FCM_SERVER_KEY", "");
    this.serverKey = (keyProp != null && !keyProp.isBlank()) ? keyProp : env;
  }

  @Override
  public void send(NotificationMessage msg) throws Exception {
    if (serverKey == null || serverKey.isBlank()) {
      log.info("[PUSH-DEV] to={} id={} title='{}' body='{}'", msg.to(), msg.id(), safe(msg.subject()), safe(msg.body()));
      return;
    }

    String title = (msg.subject() == null || msg.subject().isBlank()) ? "Notification" : msg.subject();
    String body  = msg.body() == null ? "" : msg.body();

    Map<String, Object> payload = Map.of(
            "to", msg.to(),
            "notification", Map.of("title", title, "body", body),
            "data", Map.of("id", msg.id(), "tenantId", msg.tenantId(), "channel", msg.channel())
    );

    byte[] json = mapper.writeValueAsBytes(payload);

    HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://fcm.googleapis.com/fcm/send"))
            .timeout(Duration.ofSeconds(15))
            .header("Authorization", "key=" + serverKey)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofByteArray(json))
            .build();

    HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    int code = resp.statusCode();
    if (code != 200) {
      throw new RuntimeException("FCM failed: HTTP " + code + " body=" + resp.body());
    }

    // Basic check of failure count in legacy response
    JsonNode root = mapper.readTree(resp.body());
    if (root.has("failure") && root.get("failure").asInt(0) > 0) {
      throw new RuntimeException("FCM response indicates failure(s): " + resp.body());
    }

    log.info("[PUSH] sent via FCM to={} id={}", msg.to(), msg.id());
  }

  private static String safe(String s){ return s == null ? "" : s; }
}
