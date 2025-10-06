package org.example.notifyplatform.services.rate;

import com.acme.notify.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * Enforces per-minute rate limits for all /api/* requests,
 * and monthly quota ONLY for POST /api/notifications.
 *
 * Order(30): runs AFTER IdempotencyFilter (so idempotent replays don't count)
 * and AFTER JWT filter which sets TenantContext.
 */
@Component
@Order(30)
public class RateLimitQuotaFilter extends OncePerRequestFilter {

  private static final String ATTR_QUOTA_RESERVED = "quota.reserved";

  private final RateLimitService rate;
  private final QuotaService quota;

  public RateLimitQuotaFilter(RateLimitService rate, QuotaService quota) {
    this.rate = rate;
    this.quota = quota;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
          throws ServletException, IOException {

    String path = req.getRequestURI();
    if (!path.startsWith("/api/")) {
      chain.doFilter(req, res);
      return;
    }

    String tenant = Optional.ofNullable(TenantContext.get()).orElse("tenant-dev");

    // 1) Per-minute rate limit for ALL API routes
    if (!rate.allow(tenant)) {
      res.setStatus(429);
      res.setContentType("application/json");
      res.getWriter().write("{\"error\":\"RateLimit\",\"message\":\"Rate limit exceeded\"}");
      return;
    }

    // 2) Monthly quota for POST /api/notifications only (one unit per accepted create)
    boolean needsQuota = "POST".equals(req.getMethod()) && path.equals("/api/notifications");
    boolean reserved = false;

    if (needsQuota) {
      reserved = quota.tryReserve(tenant, 1);
      if (!reserved) {
        res.setStatus(429);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"QuotaExceeded\",\"message\":\"Monthly quota exceeded\"}");
        return;
      }
      req.setAttribute(ATTR_QUOTA_RESERVED, Boolean.TRUE);
    }

    try {
      chain.doFilter(req, res);
    } finally {
      // Roll back quota reservation if the request did NOT succeed (non-2xx)
      if (needsQuota && reserved) {
        int status = res.getStatus();
        if (status < 200 || status >= 300) {
          // request didn't complete successfully → undo reservation
          quota.rollback(tenant, 1);
        }
      }
    }
  }
}
