package com.tmc.aac.attendance.domain;

import com.tmc.aac.shared.exception.BadRequestException;

import java.time.Duration;
import java.time.Instant;

/**
 * Pure domain policy bounding client-supplied offline scan timestamps during Store-and-Forward sync.
 */
public class OfflineSyncTimestampPolicy {

	private final Duration maxOfflineAge;
	private final Duration clockSkew;

	public OfflineSyncTimestampPolicy(Duration maxOfflineAge, Duration clockSkew) {
		this.maxOfflineAge = maxOfflineAge;
		this.clockSkew = clockSkew;
	}

	public Instant validate(Instant occurredAt, Instant now) {
		if (occurredAt == null) {
			throw new BadRequestException("OFFLINE_SYNC_TIMESTAMP_REQUIRED: scannedAt is required for offline sync");
		}
		if (occurredAt.isAfter(now.plus(clockSkew))) {
			throw new BadRequestException("OFFLINE_SYNC_FUTURE_TIMESTAMP: scannedAt is in the future");
		}
		if (occurredAt.isBefore(now.minus(maxOfflineAge))) {
			throw new BadRequestException("OFFLINE_SYNC_TOO_OLD: scannedAt is older than the allowed offline window of "
					+ maxOfflineAge.toHours() + "h");
		}
		return occurredAt;
	}
}
