package com.tmc.aac.attendance.port;

import com.tmc.aac.attendance.domain.AttendanceEvent;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IAttendanceRepository {

	List<AttendanceEvent> findRecent(int limit);

	List<AttendanceEvent> findRecentByEmployeeId(UUID employeeId, int limit);

	/**
	 * Persists the event immediately (not deferred to commit), so uniqueness violations surface
	 * before any side effect such as unlocking a turnstile.
	 *
	 * @throws com.tmc.aac.shared.exception.ConflictException if the nonce or transaction id already exists
	 */
	AttendanceEvent save(AttendanceEvent event);

	boolean existsByNonce(String nonce);

	Optional<AttendanceEvent> findByTransactionId(String transactionId);

	Optional<AttendanceEvent> findLatestByEmployeeId(UUID employeeId);
}
