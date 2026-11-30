package com.tmc.aac.attendance.domain;

import com.tmc.aac.shared.exception.ConflictException;

import java.util.Optional;

/**
 * Pure domain policy preventing consecutive scans in the same direction (IN->IN or OUT->OUT).
 */
public class AntiPassbackPolicy {

	private final boolean enabled;

	public AntiPassbackPolicy() {
		this(true);
	}

	public AntiPassbackPolicy(boolean enabled) {
		this.enabled = enabled;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void validate(Optional<AttendanceEvent> latestEvent, AttendanceDirection nextDirection) {
		if (!enabled) {
			return;
		}
		if (latestEvent.isPresent() && latestEvent.get().getDirection() == nextDirection) {
			throw new ConflictException(
					"ANTI_PASSBACK_VIOLATION: Consecutive " + nextDirection + " scan is not allowed");
		}
	}
}
