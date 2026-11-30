package com.tmc.aac.identity.domain;

public record ParsedQrToken(
		String employeeCode,
		Long timestampMillis,
		String nonce,
		String signature
) {
}
