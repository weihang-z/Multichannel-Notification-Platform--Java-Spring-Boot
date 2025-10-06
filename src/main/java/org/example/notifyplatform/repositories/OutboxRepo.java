package org.example.notifyplatform.repositories;

import org.example.notifyplatform.entities.OutboxEvent;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface OutboxRepo extends JpaRepository<OutboxEvent, String> {

  @Query(value = """
      SELECT * FROM outbox_event
      WHERE status = 'PENDING' AND (next_attempt_at IS NULL OR next_attempt_at <= :now)
      ORDER BY created_at
      LIMIT :limit
      FOR UPDATE SKIP LOCKED
      """, nativeQuery = true)
  List<OutboxEvent> lockNextBatch(@Param("now") Instant now,
                                  @Param("limit") int limit);

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("UPDATE OutboxEvent e SET e.status = :status WHERE e.id = :id")
  int updateStatus(@Param("id") String id, @Param("status") OutboxEvent.Status status);
}