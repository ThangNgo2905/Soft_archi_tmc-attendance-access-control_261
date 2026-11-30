package com.tmc.aac.attendance.port;

import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;

import java.util.List;
import java.util.Optional;

public interface IEdgeKioskEventRepository {

	Optional<EdgeAttendanceEvent> findByEventId(String eventId);

	Optional<EdgeAttendanceEvent> findByTransactionIdAndSequence(String transactionId, int sequence);

	/**
	 * Persists the immutable Edge event immediately, throwing ConflictException on duplicate eventId or (transactionId, sequence).
	 */
	EdgeAttendanceEvent save(EdgeAttendanceEvent event);

	List<EdgeAttendanceEvent> findRecent(int limit);
}
