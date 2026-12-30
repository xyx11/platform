package com.micro.platform.auth.mfa;

public record MfaTicket(Long userId, String authSource) {
}
