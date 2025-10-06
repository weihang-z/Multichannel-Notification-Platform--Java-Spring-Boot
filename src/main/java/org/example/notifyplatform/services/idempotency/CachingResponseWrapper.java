package org.example.notifyplatform.services.idempotency;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import java.io.*;

public class CachingResponseWrapper extends HttpServletResponseWrapper {
  private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
  private ServletOutputStream outputStream;
  private PrintWriter writer;

  public CachingResponseWrapper(HttpServletResponse response) { super(response); }

  @Override public ServletOutputStream getOutputStream() throws IOException {
    if (writer != null) throw new IllegalStateException("Writer already obtained");
    if (outputStream == null) {
      outputStream = new ServletOutputStream() {
        @Override public boolean isReady() { return true; }
        @Override public void setWriteListener(WriteListener writeListener) {}
        @Override public void write(int b) { buffer.write(b); }
      };
    }
    return outputStream;
  }

  @Override public PrintWriter getWriter() throws IOException {
    if (outputStream != null) throw new IllegalStateException("OutputStream already obtained");
    if (writer == null) writer = new PrintWriter(new OutputStreamWriter(buffer, getCharacterEncoding()), true);
    return writer;
  }
  public byte[] body(){ return buffer.toByteArray(); }
  public void copyBodyToResponse() throws IOException {
    getResponse().getOutputStream().write(buffer.toByteArray());
  }
}