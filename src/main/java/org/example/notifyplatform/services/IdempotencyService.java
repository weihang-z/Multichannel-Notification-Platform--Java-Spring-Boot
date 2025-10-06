package org.example.notifyplatform.services;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import org.example.notifyplatform.entities.IdempotencyRecord;
import org.example.notifyplatform.repositories.IdempotencyRepo;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class IdempotencyService {
  private final IdempotencyRepo repo;
  private final ObjectMapper mapper;

  public IdempotencyService(IdempotencyRepo repo, ObjectMapper mapper) {
    this.repo = repo;
    this.mapper = mapper.copy().configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
  }

  public Optional<CachedResponse> lookup(String tenantId, String key, String fingerprint) {

    var same = repo.findByTenantIdAndKeyAndRequestHash(tenantId, key, fingerprint);
    if (same.isPresent()) {
      var r = same.get();
      return Optional.of(new CachedResponse(r.getResponseStatus(), r.getResponseBody()));
    }
    // If key exists but hash differs -> caller decides to 409
    return Optional.empty();
  }

  public boolean existsWithDifferentHash(String tenantId, String key, String fingerprint) {
    return repo.findByTenantIdAndKey(tenantId, key)
            .map(r -> !r.getRequestHash().equals(fingerprint))
            .orElse(false);
  }

  public void save(String tenantId, String key, String fingerprint, int status, String body){
    var rec = IdempotencyRecord.builder()
            .tenantId(tenantId)
            .key(key)
            .requestHash(fingerprint)
            .responseStatus(status)
            .responseBody(body)
            .build();
    repo.save(rec);
  }

  public String fingerprint(String method, String path, String contentType, byte[] body){
    String canonical = canonicalize(contentType, body);
    return sha256Hex(method + "|" + path + "|" + canonical);
  }

  private String canonicalize(String contentType, byte[] body){
    try {
      if (contentType != null && contentType.contains("application/json")) {
        JsonNode node = mapper.readTree(body);
        return mapper.writeValueAsString(node); // stable key order
      }
    } catch (Exception ignore) {}
    return new String(body, StandardCharsets.UTF_8);
  }

  private static String sha256Hex(String s){
    try {
      var md = MessageDigest.getInstance("SHA-256");
      return HexFormat.of().formatHex(md.digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) { throw new RuntimeException(e); }
  }

  public record CachedResponse(int status, String body) {}
}