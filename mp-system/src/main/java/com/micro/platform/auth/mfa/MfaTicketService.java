package com.micro.platform.auth.mfa;

import com.micro.platform.common.redis.util.RedisUtil;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 第一因素通过后、MFA 验证前的短期 ticket。
 */
@Service
public class MfaTicketService {

    private static final String PREFIX = "auth:mfa:ticket:";

    private final RedisUtil redisUtil;
    private final MfaProperties properties;

    public MfaTicketService(RedisUtil redisUtil, MfaProperties properties) {
        this.redisUtil = redisUtil;
        this.properties = properties;
    }

    public String create(Long userId, String authSource) {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("userId", userId);
        value.put("authSource", authSource);
        redisUtil.set(PREFIX + ticket, value, properties.getTicketTtlSeconds(), TimeUnit.SECONDS);
        return ticket;
    }

    @SuppressWarnings("unchecked")
    public MfaTicket resolve(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return null;
        }
        Object value = redisUtil.get(PREFIX + ticket);
        if (!(value instanceof Map<?, ?> raw)) {
            return null;
        }
        Map<String, Object> map = (Map<String, Object>) raw;
        try {
            return new MfaTicket(Long.valueOf(String.valueOf(map.get("userId"))),
                    String.valueOf(map.get("authSource")));
        } catch (Exception e) {
            return null;
        }
    }

    public void consume(String ticket) {
        if (ticket != null && !ticket.isBlank()) {
            redisUtil.delete(PREFIX + ticket);
        }
    }

    public long recordFailure(String ticket) {
        String key = "auth:mfa:attempt:" + ticket;
        Long count = redisUtil.increment(key);
        redisUtil.expire(key, properties.getTicketTtlSeconds(), TimeUnit.SECONDS);
        return count == null ? 1 : count;
    }

    public void clearFailures(String ticket) {
        if (ticket != null && !ticket.isBlank()) {
            redisUtil.delete("auth:mfa:attempt:" + ticket);
        }
    }
}
