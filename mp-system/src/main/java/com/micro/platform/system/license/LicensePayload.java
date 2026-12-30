package com.micro.platform.system.license;

import java.util.List;

public record LicensePayload(int version, String licenseId, String customer, String edition,
                             String issuedAt, String expiresAt, Integer maxUsers,
                             List<String> features) {
}
