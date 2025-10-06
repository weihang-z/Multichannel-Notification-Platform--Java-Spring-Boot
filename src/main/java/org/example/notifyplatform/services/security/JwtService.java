package org.example.notifyplatform.services.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class JwtService {

  private final String secret;
  private final String issuer;
  private final ObjectMapper mapper;

  public JwtService(@Value("${app.security.jwt.secret}") String secret,
                    @Value("${app.security.jwt.issuer}") String issuer,
                    ObjectMapper mapper) {
    this.secret = secret;
    this.issuer = issuer;
    this.mapper = mapper;
  }

  /** Issue HS256 JWT valid for `ttlSeconds` seconds. */
  public String issue(String userId, String tenantId, String role, long ttlSeconds) {
    try {
      Map<String, Object> header = Map.of("alg", "HS256", "typ", "JWT");

      long now = Instant.now().getEpochSecond();
      long exp = now + ttlSeconds;

      Map<String, Object> payload = new HashMap<>();
      payload.put("iss", issuer);
      payload.put("sub", userId);
      payload.put("tid", tenantId);
      payload.put("role", role);
      payload.put("iat", now);
      payload.put("exp", exp);

      String h = base64Url(mapper.writeValueAsBytes(header));
      String p = base64Url(mapper.writeValueAsBytes(payload));
      String sig = sign(h + "." + p);

      return h + "." + p + "." + sig;
    } catch (Exception e) {
      throw new RuntimeException("JWT issue failed", e);
    }
  }

  /** Parse & verify HS256 JWT; throws on any verification problem. */
  public VerifiedToken parse(String token) {
    try {
      String[] parts = token.split("\\.");
      if (parts.length != 3) throw new IllegalArgumentException("Malformed JWT");
      String h = parts[0], p = parts[1], s = parts[2];

      String expected = sign(h + "." + p);
      if (!constantTimeEq(expected, s)) throw new IllegalArgumentException("Bad signature");

      Map<String, Object> header = mapper.readValue(fromBase64Url(h), new TypeReference<>() {});
      if (!"HS256".equals(header.get("alg"))) throw new IllegalArgumentException("Unsupported alg");

      Map<String, Object> claims = mapper.readValue(fromBase64Url(p), new TypeReference<>() {});

      String iss = (String) claims.get("iss");
      if (iss == null || !iss.equals(issuer)) throw new IllegalArgumentException("Bad issuer");

      Number expN = (Number) claims.get("exp");
      if (expN == null) throw new IllegalArgumentException("Missing exp");
      long now = Instant.now().getEpochSecond();
      if (now >= expN.longValue()) throw new IllegalArgumentException("Token expired");

      String sub = (String) claims.get("sub");
      String tid = (String) claims.get("tid");
      String role = (String) claims.get("role");
      Number iatN = (Number) claims.get("iat");

      return new VerifiedToken(sub, tid, role,
              iatN == null ? 0L : iatN.longValue(), expN.longValue());
    } catch (RuntimeException re) {
      throw re;
    } catch (Exception e) {
      throw new RuntimeException("JWT parse failed", e);
    }
  }

  public record VerifiedToken(String subject, String tenantId, String role, long iat, long exp) {}

  private String sign(String data) throws Exception {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return base64Url(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
  }

  private static String base64Url(byte[] bytes) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
  }
  private static byte[] fromBase64Url(String s) {
    return Base64.getUrlDecoder().decode(s);
  }
  private static boolean constantTimeEq(String a, String b) {
    if (a.length() != b.length()) return false;
    int r = 0;
    for (int i = 0; i < a.length(); i++) r |= a.charAt(i) ^ b.charAt(i);
    return r == 0;
  }
}
