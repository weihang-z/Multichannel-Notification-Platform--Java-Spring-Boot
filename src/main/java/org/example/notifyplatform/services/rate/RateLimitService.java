package org.example.notifyplatform.services.rate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Fixed-window per-minute rate limiter using Redis + Lua.
 * Key form: rl:{tenant}:{yyyyMMddHHmm} (UTC).
 */
@Service
public class RateLimitService {

  private static final byte[] LUA = ("""
      local key = KEYS[1]
      local limit = tonumber(ARGV[1])
      local ttl = tonumber(ARGV[2])
      local current = redis.call('INCR', key)
      if current == 1 then redis.call('PEXPIRE', key, ttl) end
      if current > limit then return 0 else return 1 end
      """).getBytes(StandardCharsets.UTF_8);

  private final StringRedisTemplate redis;
  private final int perMinute;

  public RateLimitService(StringRedisTemplate redis,
                          @Value("${app.rateLimit.perMinute:60}") int perMinute) {
    this.redis = redis;
    this.perMinute = perMinute;
  }

  public boolean allow(String tenant) {
    String key = "rl:" + tenant + ":" + minuteKey();
    byte[] k = key.getBytes(StandardCharsets.UTF_8);
    byte[] lim = String.valueOf(perMinute).getBytes(StandardCharsets.UTF_8);
    byte[] ttl = String.valueOf(60_000).getBytes(StandardCharsets.UTF_8);
    Long ok = redis.execute((RedisCallback<Long>) conn ->
            conn.scriptingCommands().eval(LUA, ReturnType.INTEGER, 1, k, lim, ttl));
    return ok != null && ok == 1L;
  }

  private static String minuteKey() {
    return ZonedDateTime.now(ZoneOffset.UTC).format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
  }
}