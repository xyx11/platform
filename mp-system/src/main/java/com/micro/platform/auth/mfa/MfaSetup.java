package com.micro.platform.auth.mfa;

import java.time.Instant;

public record MfaSetup(String secret, String otpauthUri) {
}
