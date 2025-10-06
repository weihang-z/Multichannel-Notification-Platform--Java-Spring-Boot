package org.example.notifyplatform.repositories;

import org.example.notifyplatform.entities.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TenantRepo extends JpaRepository<Tenant, String> {
  Optional<Tenant> findByName(String name);
}
