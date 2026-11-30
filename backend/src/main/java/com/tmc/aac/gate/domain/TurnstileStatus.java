package com.tmc.aac.gate.domain;

/**
 * Physical outcome states returned by turnstile command or status lookup APIs.
 */
public enum TurnstileStatus {
	OPEN_CONFIRMED,
	DENIED,
	OPEN_UNKNOWN,
	NOT_FOUND
}
