package com.micro.platform.system.config;

import cn.dev33.satoken.stp.StpUtil;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.util.StringUtils;

import java.security.Principal;

/**
 * 校验 STOMP 通道，防止匿名客户端连接并读取其他用户的通知。
 */
public class WebSocketAuthChannelInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
            authenticate(accessor);
        } else if (command == StompCommand.SUBSCRIBE) {
            String userId = requireUser(accessor);
            if (!isAllowedSubscription(accessor.getDestination(), userId)) {
                throw new MessageDeliveryException("无权订阅该 WebSocket 目的地");
            }
        } else if (command == StompCommand.SEND) {
            requireUser(accessor);
            String destination = accessor.getDestination();
            if (destination == null || !destination.startsWith("/app/")) {
                throw new MessageDeliveryException("不允许直接向消息代理发布消息");
            }
        }
        return message;
    }

    private void authenticate(StompHeaderAccessor accessor) {
        String authorization = firstNonBlank(
                accessor.getFirstNativeHeader("Authorization"),
                accessor.getFirstNativeHeader("authorization"),
                accessor.getFirstNativeHeader("token"));
        if (!StringUtils.hasText(authorization)) {
            throw new MessageDeliveryException("WebSocket 未提供登录令牌");
        }
        String token = authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                ? authorization.substring(7).trim() : authorization.trim();
        Object loginId;
        try {
            loginId = StpUtil.getLoginIdByToken(token);
        } catch (Exception e) {
            throw new MessageDeliveryException("WebSocket 登录状态失效");
        }
        if (loginId == null) {
            throw new MessageDeliveryException("WebSocket 登录状态失效");
        }
        accessor.setUser(new StompPrincipal(loginId.toString()));
    }

    private String requireUser(StompHeaderAccessor accessor) {
        Principal user = accessor.getUser();
        if (user == null || !StringUtils.hasText(user.getName())) {
            throw new MessageDeliveryException("WebSocket 未认证");
        }
        return user.getName();
    }

    /**
     * 广播主题和用户目的地面向已认证用户开放；普通队列只能订阅属于自己的通知队列。
     */
    static boolean isAllowedSubscription(String destination, String userId) {
        if (!StringUtils.hasText(destination) || !StringUtils.hasText(userId)) {
            return false;
        }
        if ((destination.startsWith("/topic/") && destination.length() > "/topic/".length())
                || (destination.startsWith("/user/queue/")
                && destination.length() > "/user/queue/".length())) {
            return true;
        }
        return destination.equals("/queue/notification." + userId);
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private static final class StompPrincipal implements Principal {
        private final String name;

        private StompPrincipal(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }
    }
}
