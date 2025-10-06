package org.example.notifyplatform.entities;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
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
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "delivery_attempt", schema = "notify-platform")
public class DeliveryAttempt {

  public enum Outcome { SUCCESS, FAILURE }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  @Column(name = "id", nullable = false)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  @JoinColumn(name = "notification_id", nullable = false)
  private Notification notification;

  @Column(name = "channel", nullable = false, length = 16)
  private String channel;

  @Column(name = "outcome", nullable = false, length = 16)
  private Outcome outcome;

  @Lob
  @Column(name = "detail")
  private String detail;

  @ColumnDefault("CURRENT_TIMESTAMP")
  @Column(name = "created_at")
  private Instant createdAt;

  public static DeliveryAttempt success(Notification notification, String channel, String detail) {
    return DeliveryAttempt.builder()
            .notification(notification).channel(channel)
            .outcome(Outcome.SUCCESS).detail(detail).build();
  }

  public static DeliveryAttempt failure(Notification notification, String channel, String detail) {
    return DeliveryAttempt.builder()
            .notification(notification).channel(channel)
            .outcome(Outcome.FAILURE).detail(detail).build();
  }

}