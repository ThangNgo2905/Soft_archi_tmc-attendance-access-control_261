package com.tmc.aac.attendance.domain;

import java.util.Locale;

/**
 * Maps between Core display factory names (e.g., "Binh Duong") and Edge short codes (e.g., "BD").
 */
public final class FactoryCodeMapper {

	private FactoryCodeMapper() {
	}

	public static String canonicalShortCode(String rawFactoryCode) {
		if (rawFactoryCode == null || rawFactoryCode.isBlank()) {
			return "UNKNOWN";
		}
		String normalized = rawFactoryCode.trim()
				.toUpperCase(Locale.ROOT)
				.replace('-', '_')
				.replace(' ', '_');
		return switch (normalized) {
			case "BD", "BINH_DUONG", "BINHDUONG" -> "BD";
			case "LA", "LONG_AN", "LONGAN" -> "LA";
			default -> rawFactoryCode.trim();
		};
	}

	public static boolean matchesFactory(String left, String right) {
		String leftCode = canonicalShortCode(left);
		String rightCode = canonicalShortCode(right);
		return !"UNKNOWN".equals(leftCode) && leftCode.equals(rightCode);
	}

	public static String resolveForEdgeCache(String employeeFactoryCode, String requestedFactoryId) {
		if (requestedFactoryId != null
				&& !requestedFactoryId.isBlank()
				&& matchesFactory(employeeFactoryCode, requestedFactoryId)) {
			return requestedFactoryId.trim();
		}
		return canonicalShortCode(employeeFactoryCode);
	}
}
