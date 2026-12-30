package com.micro.platform.auth.password;

import com.micro.platform.common.redis.util.RedisUtil;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 密码过期后修改密码的一次性 ticket。默认 10 分钟。
 */
@Service
public class PasswordExpiryTicketService {

    private static final String PREFIX = "auth:password:expired:";
    private static final long TTL_SECONDS = 600;

    private final RedisUtil redisUtil;

    public PasswordExpiryTicketService(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }

    public String create(Long userId, String authSource) {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("userId", userId);
        value.put("authSource", authSource);
        redisUtil.set(PREFIX + ticket, value, TTL_SECONDS, TimeUnit.SECONDS);
        return ticket;
    }

    @SuppressWarnings("unchecked")
    public PasswordExpiryTicket resolve(String ticket) {
        if (ticket == null || ticket.isBlank()) {
            return null;
        }
        Object value = redisUtil.get(PREFIX + ticket);
        if (!(value instanceof Map<?, ?> raw)) {
            return null;
        }
        Map<String, Object> map = (Map<String, Object>) raw;
        try {
            return new PasswordExpiryTicket(Long.valueOf(String.valueOf(map.get("userId"))),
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
}
