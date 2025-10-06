package org.example.notifyplatform.entities;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "notification", schema = "notify-platform")
public class Notification {


  public enum Channel { EMAIL, SMS, PUSH, IN_APP }
  public enum Status  { NEW, QUEUED, SENT, FAILED }

  @Id
  @Column(name = "id", nullable = false, length = 36)
  private String id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @OnDelete(action = OnDeleteAction.CASCADE)
  @JoinColumn(name = "tenant_id", nullable = false)
  private Tenant tenant;

  @Column(name = "type", nullable = false, length = 16)
  private String type;


  @Enumerated(EnumType.STRING)
  @Column(name = "type", nullable = false, length = 16)
  private Channel channel;


  @Column(name = "recipient", nullable = false, length = 320)
  private String recipient;

  @Column(name = "subject", length = 200)
  private String subject;

  @Lob
  @Column(name = "body")
  private String body;

  @Column(name = "status", nullable = false, length = 16)
  private Status status;

  @ColumnDefault("CURRENT_TIMESTAMP")
  @Column(name = "created_at")
  private Instant createdAt;

  public static Notification ofQueuedEmail(
          String id, Tenant tenant, String to, String subject, String body) {
    return Notification.builder()
            .id(id).tenant(tenant).channel(Channel.EMAIL)
            .recipient(to).subject(subject).body(body)
            .status(Status.QUEUED)
            .build();
  }
}