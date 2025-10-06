package org.example.notifyplatform.services.worker;

import org.example.notifyplatform.dtos.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

@Service
public class SmsSender implements NotificationSender {
  private static final Logger log = LoggerFactory.getLogger(SmsSender.class);
  private final HttpClient http;

  private final String accountSid;
  private final String authToken;
  private final String fromNumber;

  public SmsSender(
          @Value("${app.providers.twilio.accountSid:}") String sidProp,
          @Value("${app.providers.twilio.authToken:}") String tokenProp,
          @Value("${app.providers.twilio.from:+15550000000}") String fromProp
  ) {
    this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    this.accountSid = pick(sidProp, System.getenv("TWILIO_ACCOUNT_SID"));
    this.authToken  = pick(tokenProp, System.getenv("TWILIO_AUTH_TOKEN"));
    this.fromNumber = fromProp;
  }

  @Override
  public void send(NotificationMessage msg) throws Exception {
    if (isBlank(accountSid) || isBlank(authToken)) {
      log.info("[SMS-DEV] to={} id={} body='{}'", msg.to(), msg.id(), safe(msg.body()));
      return;
    }

    String url = "https://api.twilio.com/2010-04-01/Accounts/" + accountSid + "/Messages.json";
    String form = "To=" + enc(msg.to()) + "&From=" + enc(fromNumber) + "&Body=" + enc(safe(msg.body()));

    String basic = Base64.getEncoder().encodeToString((accountSid + ":" + authToken).getBytes(StandardCharsets.UTF_8));
    HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(15))
            .header("Authorization", "Basic " + basic)
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form))
            .build();

    HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

    // Twilio returns 201 on success
    if (resp.statusCode() != 201) {
      throw new RuntimeException("Twilio failed: HTTP " + resp.statusCode() + " body=" + resp.body());
    }

    log.info("[SMS] sent via Twilio to={} id={}", msg.to(), msg.id());
  }

  private static String pick(String a, String b) { return (a != null && !a.isBlank()) ? a : (b == null ? "" : b); }
  private static boolean isBlank(String s){ return s == null || s.isBlank(); }
  private static String enc(String s){ return URLEncoder.encode(s, StandardCharsets.UTF_8); }
  private static String safe(String s){ return s == null ? "" : s; }
}