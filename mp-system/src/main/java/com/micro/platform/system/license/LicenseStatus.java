package com.micro.platform.system.license;

import java.util.List;

public record LicenseStatus(boolean enabled, boolean valid, String customer, String edition,
                            String licenseId, String issuedAt, String expiresAt, Integer maxUsers,
                            List<String> features, Long daysRemaining, String message) {
}
