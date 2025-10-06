package org.example.notifyplatform.services.idempotency;

import com.acme.notify.tenant.TenantContext;
import jakarta.servlet.*;
import jakarta.servlet.http.*;

import org.example.notifyplatform.services.IdempotencyService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Component
@Order(20)
public class IdempotencyFilter implements Filter {

  private final IdempotencyService service;
  public IdempotencyFilter(IdempotencyService service) { this.service = service; }

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
          throws IOException, ServletException {
    HttpServletRequest req = (HttpServletRequest) request;
    HttpServletResponse res = (HttpServletResponse) response;

    if (!"POST".equals(req.getMethod())) { chain.doFilter(request, response); return; }

    String key = req.getHeader("Idempotency-Key");
    if (key == null || key.isBlank()) { chain.doFilter(request, response); return; }

    String tenantId = Optional.ofNullable(TenantContext.get()).orElse("tenant-dev");
    ReReadableRequestWrapper reqWrap = new ReReadableRequestWrapper(req);
    CachingResponseWrapper resWrap = new CachingResponseWrapper(res);

    String fp = service.fingerprint(req.getMethod(), req.getRequestURI(),
            req.getContentType(), reqWrap.body());

    if (service.existsWithDifferentHash(tenantId, key, fp)) {
      res.setStatus(409);
      res.setContentType("application/json");
      res.getWriter().write("""
          {"error":"IdempotencyConflict","message":"Key reused with different request body"}
          """);
      return;
    }

    // Exact match
    var cached = service.lookup(tenantId, key, fp);
    if (cached.isPresent()) {
      var c = cached.get();
      res.setStatus(c.status());
      res.setContentType("application/json");
      res.getWriter().write(c.body());
      return;
    }

    // Proceed to controller
    chain.doFilter(reqWrap, resWrap);

    int status = resWrap.getStatus();
    boolean cacheable = status < 500;
    if (cacheable) {
      String body = new String(resWrap.body(), StandardCharsets.UTF_8);
      service.save(tenantId, key, fp, status, body);
    }
    // finally write out the body
    resWrap.copyBodyToResponse();
  }
}