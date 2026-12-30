package com.micro.platform.system.config;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebSocketAuthChannelInterceptorTest {

    private final WebSocketAuthChannelInterceptor interceptor = new WebSocketAuthChannelInterceptor();

    @Test
    void subscriptionPolicyOnlyAllowsOwnQueueOrAuthenticatedTopics() {
        assertTrue(WebSocketAuthChannelInterceptor.isAllowedSubscription("/queue/notification.7", "7"));
        assertTrue(WebSocketAuthChannelInterceptor.isAllowedSubscription("/topic/notification", "7"));
        assertTrue(WebSocketAuthChannelInterceptor.isAllowedSubscription("/user/queue/messages", "7"));
        assertFalse(WebSocketAuthChannelInterceptor.isAllowedSubscription("/queue/notification.8", "7"));
        assertFalse(WebSocketAuthChannelInterceptor.isAllowedSubscription("/queue/messages", "7"));
        assertFalse(WebSocketAuthChannelInterceptor.isAllowedSubscription("/topic/", "7"));
    }

    @Test
    void connectWithoutTokenIsRejected() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () -> interceptor.preSend(message, null));
    }

    @Test
    void connectWithInvalidTokenIsRejected() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.addNativeHeader("Authorization", "Bearer invalid-token");
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () -> interceptor.preSend(message, null));
    }

    @Test
    void authenticatedUserCanSubscribeToOwnQueueAndPublicTopic() {
        assertAllowedSubscription("/queue/notification.7", "7");
        assertAllowedSubscription("/topic/notification", "7");
    }

    @Test
    void authenticatedUserCannotSubscribeToOtherUsersQueue() {
        assertDeniedSubscription("/queue/notification.8", "7");
    }

    @Test
    void authenticatedUserCannotPublishDirectlyToBroker() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setDestination("/topic/notification");
        accessor.setUser(() -> "7");
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () -> interceptor.preSend(message, null));
    }

    private void assertAllowedSubscription(String destination, String userId) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        accessor.setUser(() -> userId);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
        assertSame(message, interceptor.preSend(message, null));
    }

    private void assertDeniedSubscription(String destination, String userId) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination(destination);
        accessor.setUser(() -> userId);
        Message<byte[]> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () -> interceptor.preSend(message, null));
    }
}
