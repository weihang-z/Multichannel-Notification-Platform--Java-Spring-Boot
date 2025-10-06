package org.example.notifyplatform.services.webhooks;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
public class HmacVerifier {
  private static final Logger log = LoggerFactory.getLogger(HmacVerifier.class);
  private static final long MAX_SKEW_SECONDS = 300; // ±5 minutes

  /** Header format: "t=<unix>,v1=<hex-sha256>" */
  public boolean verify(String secret, String rawBody, String signatureHeader) {
    if (secret == null || secret.isBlank()) {
      log.warn("[WEBHOOK] No secret configured; SKIPPING verification (dev mode).");
      return true;
    }
    if (signatureHeader == null || signatureHeader.isBlank()) {
      log.warn("[WEBHOOK] Missing X-Signature header");
      return false;
    }
    Map<String,String> kv = parseHeader(signatureHeader);
    String tsStr = kv.get("t");
    String v1 = kv.get("v1");
    if (tsStr == null || v1 == null) {
      log.warn("[WEBHOOK] Malformed X-Signature header: {}", signatureHeader);
      return false;
    }
    long ts;
    try { ts = Long.parseLong(tsStr); } catch (NumberFormatException e) { return false; }
    long now = Instant.now().getEpochSecond();
    if (Math.abs(now - ts) > MAX_SKEW_SECONDS) {
      log.warn("[WEBHOOK] Timestamp outside allowed skew (now={}, t={})", now, ts);
      return false;
    }
    String base = tsStr + "." + rawBody;
    String expected = hmacSha256Hex(secret, base);
    return constantTimeEq(expected, v1.toLowerCase());
  }

  private static Map<String,String> parseHeader(String s) {
    Map<String,String> m = new HashMap<>();
    for (String part : s.split(",")) {
      String[] kv = part.trim().split("=", 2);
      if (kv.length == 2) m.put(kv[0].trim(), kv[1].trim());
    }
    return m;
  }

  private static String hmacSha256Hex(String key, String data) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      byte[] out = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
      StringBuilder sb = new StringBuilder(out.length * 2);
      for (byte b : out) sb.append(String.format("%02x", b));
      return sb.toString();
    } catch (Exception e) {
      throw new RuntimeException("HMAC calc failed", e);
    }
  }

  private static boolean constantTimeEq(String a, String b) {
    if (a == null || b == null || a.length() != b.length()) return false;
    int r = 0;
    for (int i = 0; i < a.length(); i++) r |= a.charAt(i) ^ b.charAt(i);
    return r == 0;
  }
}