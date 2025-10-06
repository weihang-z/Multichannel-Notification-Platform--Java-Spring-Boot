package org.example.notifyplatform.services.security;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

  private final JwtService jwt;

  public AuthController(JwtService jwt) {
    this.jwt = jwt;
  }

  public record TokenRequest(String tenantId, String userId, String role, Long ttlSeconds) {}
  public record TokenResponse(String token, long expiresAt) {}

  @PostMapping("/token")
  public ResponseEntity<TokenResponse> token(@RequestBody(required = false) TokenRequest req) {
    String tenant = req != null && req.tenantId() != null ? req.tenantId() : "00000000-0000-0000-0000-000000000001";
    String user   = req != null && req.userId()   != null ? req.userId()   : "demo-user";
    String role   = req != null && req.role()     != null ? req.role()     : "ADMIN";
    long ttl      = req != null && req.ttlSeconds()!= null ? req.ttlSeconds() : 3600L;

    String token = jwt.issue(user, tenant, role, ttl);
    long exp = System.currentTimeMillis()/1000L + ttl;
    return ResponseEntity.ok(new TokenResponse(token, exp));
  }
}
