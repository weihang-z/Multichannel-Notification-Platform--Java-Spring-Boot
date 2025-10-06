package org.example.notifyplatform.entities;

import java.sql.Timestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "inapp_message", indexes = {
        @Index(name = "idx_inapp_tenant_created", columnList = "tenant_id,created_at")
})
public class InAppMessage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "tenant_id", nullable = false, length = 36)
  private String tenantId;

  @Column(name = "user_id", nullable = false, length = 160)
  private String userId; // recipient identity for in-app inbox

  @Column(length = 200)
  private String subject;

  @Lob
  @Column(columnDefinition = "TEXT")
  private String body;

  @Column(name = "created_at", insertable = false, updatable = false)
  private Timestamp createdAt;

  public InAppMessage() {}

  public InAppMessage(String tenantId, String userId, String subject, String body) {
    this.tenantId = tenantId;
    this.userId = userId;
    this.subject = subject;
    this.body = body;
  }

  public Long getId() { return id; }
  public String getTenantId() { return tenantId; }
  public String getUserId() { return userId; }
  public String getSubject() { return subject; }
  public String getBody() { return body; }
  public Timestamp getCreatedAt() { return createdAt; }

  public void setId(Long id) { this.id = id; }
  public void setTenantId(String tenantId) { this.tenantId = tenantId; }
  public void setUserId(String userId) { this.userId = userId; }
  public void setSubject(String subject) { this.subject = subject; }
  public void setBody(String body) { this.body = body; }
  public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}