package org.example.notifyplatform.services.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.example.notifyplatform.services.tenant.TenantContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

  private final JwtService jwt;

  public JwtAuthFilter(JwtService jwt) {
    this.jwt = jwt;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
          throws ServletException, IOException {
    String h = req.getHeader("Authorization");
    try {
      if (h != null && h.startsWith("Bearer ")) {
        var vt = jwt.parse(h.substring(7));
        // Set tenant for downstream layers
        TenantContext.set(vt.tenantId());
        // Build Authentication with role
        var auth = new UsernamePasswordAuthenticationToken(
                vt.subject(), null,
                vt.role() == null ? List.of()
                        : List.of(new SimpleGrantedAuthority("ROLE_" + vt.role())));
        SecurityContextHolder.getContext().setAuthentication(auth);
      }
      chain.doFilter(req, res);
    } finally {
      TenantContext.clear();
    }
  }
}
