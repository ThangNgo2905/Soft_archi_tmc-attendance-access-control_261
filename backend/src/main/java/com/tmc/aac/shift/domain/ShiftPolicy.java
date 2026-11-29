package com.tmc.aac.shift.domain;

import com.tmc.aac.shared.exception.ConflictException;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Pure domain policy validating whether an attendance scan occurred inside the allowed shift window.
 */
public final class ShiftPolicy {

	private final LocalTime shiftStart;
	private final LocalTime shiftEnd;
	private final ZoneId zoneId;

	public ShiftPolicy(LocalTime shiftStart, LocalTime shiftEnd, ZoneId zoneId) {
		this.shiftStart = shiftStart;
		this.shiftEnd = shiftEnd;
		this.zoneId = zoneId;
	}

	public LocalTime getShiftStart() {
		return shiftStart;
	}

	public LocalTime getShiftEnd() {
		return shiftEnd;
	}

	public ZoneId getZoneId() {
		return zoneId;
	}

	public void validate(Instant occurredAt) {
		LocalTime time = occurredAt.atZone(zoneId).toLocalTime();
		boolean allowed;
		if (shiftStart.equals(shiftEnd)) {
			allowed = false;
		} else if (shiftStart.isBefore(shiftEnd)) {
			allowed = !time.isBefore(shiftStart)
					&& (shiftEnd.equals(LocalTime.MAX) || time.isBefore(shiftEnd));
		} else {
			allowed = !time.isBefore(shiftStart) || time.isBefore(shiftEnd);
		}
		if (!allowed) {
			throw new ConflictException("OUTSIDE_SHIFT: Scan occurred outside configured shift window");
		}
	}
}
