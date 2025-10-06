package org.example.notifyplatform.repositories;

import org.example.notifyplatform.entities.IdempotencyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyRepo extends JpaRepository<IdempotencyRecord, Long> {

  Optional<IdempotencyRecord> findByTenantIdAndKey(String tenantId, String key);

  Optional<IdempotencyRecord> findByTenantIdAndKeyAndRequestHash(
          String tenantId, String key, String requestHash);
}