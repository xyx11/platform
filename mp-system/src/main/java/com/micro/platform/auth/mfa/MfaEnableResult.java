package com.micro.platform.auth.mfa;

import java.util.List;

public record MfaEnableResult(List<String> recoveryCodes) {
}
