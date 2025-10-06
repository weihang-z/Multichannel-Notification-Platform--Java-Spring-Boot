package org.example.notifyplatform.services.rate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;

@Service
public class QuotaService {

  // Atomically reserve "cost" if (current + cost) <= cap, else return 0 (no change)
  private static final byte[] LUA_RESERVE = ("""
      local key = KEYS[1]
      local cap = tonumber(ARGV[1])
      local cost = tonumber(ARGV[2])
      local ttlMillis = tonumber(ARGV[3])
      local cur = tonumber(redis.call('GET', key) or '0')
      if (cur + cost) <= cap then
        local after = redis.call('INCRBY', key, cost)
        if after == cost then redis.call('PEXPIRE', key, ttlMillis) end
        return 1
      else
        return 0
      end
      """).getBytes(StandardCharsets.UTF_8);

  // Roll back a previous reservation by decreasing, but never below 0
  private static final byte[] LUA_ROLLBACK = ("""
      local key = KEYS[1]
      local cost = tonumber(ARGV[1])
      local cur = tonumber(redis.call('GET', key) or '0')
      if cur <= cost then
        redis.call('SET', key, 0)
      else
        redis.call('DECRBY', key, cost)
      end
      return 1
      """).getBytes(StandardCharsets.UTF_8);

  private final StringRedisTemplate redis;
  private final long monthlyCap; // default if not overridden externally

  public QuotaService(StringRedisTemplate redis,
                      @Value("${app.quota.monthly:1000000}") long monthlyCap) {
    this.redis = redis;
    this.monthlyCap = monthlyCap;
  }

  /** Try to reserve 'cost' from this month's quota; returns true if allowed. */
  public boolean tryReserve(String tenant, int cost) {
    String key = keyFor(tenant);
    long ttl = millisUntilFirstOfNextMonthUtc();
    byte[] k = key.getBytes(StandardCharsets.UTF_8);
    byte[] cap = String.valueOf(monthlyCap).getBytes(StandardCharsets.UTF_8);
    byte[] c = String.valueOf(cost).getBytes(StandardCharsets.UTF_8);
    byte[] t = String.valueOf(ttl).getBytes(StandardCharsets.UTF_8);
    Long ok = redis.execute((RedisCallback<Long>) conn ->
            conn.scriptingCommands().eval(LUA_RESERVE, ReturnType.INTEGER, 1, k, cap, c, t));
    return ok != null && ok == 1L;
  }

  /** Roll back a prior reservation (e.g., if the request ultimately fails). */
  public void rollback(String tenant, int cost) {
    String key = keyFor(tenant);
    byte[] k = key.getBytes(StandardCharsets.UTF_8);
    byte[] c = String.valueOf(cost).getBytes(StandardCharsets.UTF_8);
    redis.execute((RedisCallback<Long>) conn ->
            conn.scriptingCommands().eval(LUA_ROLLBACK, ReturnType.INTEGER, 1, k, c));
  }

  private static String keyFor(String tenant) {
    String ym = ZonedDateTime.now(ZoneOffset.UTC).format(java.time.format.DateTimeFormatter.ofPattern("yyyyMM"));
    return "quota:" + tenant + ":" + ym;
  }

  private static long millisUntilFirstOfNextMonthUtc() {
    LocalDate now = LocalDate.now(ZoneOffset.UTC);
    LocalDate firstNext = now.with(TemporalAdjusters.firstDayOfNextMonth());
    return java.time.Duration.between(now.atStartOfDay(ZoneOffset.UTC), firstNext.atStartOfDay(ZoneOffset.UTC)).toMillis();
  }
}
