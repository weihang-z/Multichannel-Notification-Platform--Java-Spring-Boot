package org.example.notifyplatform.entities;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "outbox_event", schema = "notify-platform")
public class OutboxEvent {

  public enum Status { PENDING, SENT, FAILED }

  @Id
  @Column(name = "id", nullable = false, length = 36)
  private String id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  @JoinColumn(name = "tenant_id", nullable = false)
  private Tenant tenant;

  @Column(name = "aggregate_type", nullable = false, length = 64)
  private String aggregateType;

  @Column(name = "aggregate_id", nullable = false, length = 36)
  private String aggregateId;

  @Column(name = "event_type", nullable = false, length = 64)
  private String eventType;

  @Lob
  @Column(name = "payload", nullable = false)
  private String payload;

  @Column(name = "status", nullable = false, length = 16)
  private Status status;

  @ColumnDefault("0")
  @Column(name = "attempts", nullable = false)
  private Integer attempts;

  @Column(name = "next_attempt_at")
  private Instant nextAttemptAt;

  @ColumnDefault("CURRENT_TIMESTAMP")
  @Column(name = "created_at")
  private Instant createdAt;

  @Column(name = "last_attempt_at")
  private Instant lastAttemptAt;

  /* Domain helpers used by the publisher */
  public void markSent() {
    this.status = Status.SENT;
    this.lastAttemptAt = Instant.now();
    this.nextAttemptAt = null;
  }

  public void markFailedWithBackoff() {
    this.status = Status.PENDING;
    this.attempts += 1;
    this.lastAttemptAt = Instant.now();
    // exponential backoff: min 1s, max 5 min
    long delaySec = Math.min((long)Math.pow(2, attempts), 300L);
    this.nextAttemptAt = Instant.now().plusSeconds(delaySec);
  }

  public Tenant partitionKey() {
    return tenant;
  }

}