package org.example.notifyplatform.services.idempotency;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.io.*;

public class ReReadableRequestWrapper extends HttpServletRequestWrapper {
  private final byte[] cached;

  public ReReadableRequestWrapper(HttpServletRequest request) throws IOException {
    super(request);
    try (var is = request.getInputStream(); var baos = new ByteArrayOutputStream()) {
      is.transferTo(baos);
      this.cached = baos.toByteArray();
    }
  }
  @Override public ServletInputStream getInputStream() {
    ByteArrayInputStream bais = new ByteArrayInputStream(cached);
    return new ServletInputStream() {
      @Override public boolean isFinished() { return bais.available() == 0; }
      @Override public boolean isReady() { return true; }
      @Override public void setReadListener(ReadListener readListener) {}
      @Override public int read() { return bais.read(); }
    };
  }
  public byte[] body(){ return cached; }
}