package com.tmc.aac.identity.domain;

import com.tmc.aac.shared.exception.BadRequestException;

import java.util.Locale;

/**
 * Supported dynamic QR wire formats: Edge Kiosk v1 pipe-delimited or canonical JSON.
 */
public enum QrTokenFormat {
	EDGE_V1,
	JSON;

	public static QrTokenFormat fromParam(String raw) {
		if (raw == null || raw.isBlank()) {
			return EDGE_V1;
		}
		return switch (raw.trim().toLowerCase(Locale.ROOT)) {
			case "edge", "edge_v1", "v1" -> EDGE_V1;
			case "json" -> JSON;
			default -> throw new BadRequestException(
					"INVALID_QR_FORMAT_PARAM: Supported formats are 'edge' and 'json'");
		};
	}
}
