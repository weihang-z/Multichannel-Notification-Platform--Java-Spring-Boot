package org.example.notifyplatform.services.tenant;

public final class TenantContext {
  private static final ThreadLocal<String> TL = new ThreadLocal<>();
  private TenantContext() {}
  public static void set(String t){ TL.set(t); }
  public static String get(){ return TL.get(); }
  public static void clear(){ TL.remove(); }
}
