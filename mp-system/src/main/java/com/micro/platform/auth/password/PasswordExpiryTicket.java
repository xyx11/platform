package com.micro.platform.auth.password;

public record PasswordExpiryTicket(Long userId, String authSource) {
}
