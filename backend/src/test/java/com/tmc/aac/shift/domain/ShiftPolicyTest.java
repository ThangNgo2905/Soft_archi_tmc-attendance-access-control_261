package com.tmc.aac.shift.domain;

import com.tmc.aac.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShiftPolicyTest {

	@Test
	void daytimeShiftAllowsInsideAndRejectsOutside() {
		ShiftPolicy policy = new ShiftPolicy(
				LocalTime.of(8, 0),
				LocalTime.of(17, 0),
				ZoneId.of("Asia/Ho_Chi_Minh"));

		// 09:00 Asia/Ho_Chi_Minh = 02:00 UTC
		assertDoesNotThrow(() -> policy.validate(Instant.parse("2026-11-29T02:00:00Z")));

		// 07:30 Asia/Ho_Chi_Minh = 00:30 UTC
		ConflictException early = assertThrows(
				ConflictException.class,
				() -> policy.validate(Instant.parse("2026-11-29T00:30:00Z")));
		assertTrue(early.getMessage().contains("OUTSIDE_SHIFT"));

		// 17:00 exclusive = 10:00 UTC
		ConflictException atEnd = assertThrows(
				ConflictException.class,
				() -> policy.validate(Instant.parse("2026-11-29T10:00:00Z")));
		assertTrue(atEnd.getMessage().contains("OUTSIDE_SHIFT"));
	}

	@Test
	void overnightShiftHandlesMidnightBoundary() {
		ShiftPolicy nightShift = new ShiftPolicy(
				LocalTime.of(22, 0),
				LocalTime.of(6, 0),
				ZoneOffset.UTC);

		assertDoesNotThrow(() -> nightShift.validate(Instant.parse("2026-11-29T23:30:00Z")));
		assertDoesNotThrow(() -> nightShift.validate(Instant.parse("2026-11-30T03:00:00Z")));
		assertThrows(ConflictException.class,
				() -> nightShift.validate(Instant.parse("2026-11-29T14:00:00Z")));
	}

	@Test
	void emptyShiftAlwaysRejectsAndFullDayAlwaysAllows() {
		ShiftPolicy empty = new ShiftPolicy(LocalTime.MIN, LocalTime.MIN, ZoneOffset.UTC);
		assertThrows(ConflictException.class, () -> empty.validate(Instant.parse("2026-11-29T08:00:00Z")));

		ShiftPolicy fullDay = new ShiftPolicy(LocalTime.MIN, LocalTime.MAX, ZoneOffset.UTC);
		assertDoesNotThrow(() -> fullDay.validate(Instant.parse("2026-11-29T23:59:59Z")));
	}
}
