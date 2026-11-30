package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.attendance.port.IEdgeKioskEventRepository;
import com.tmc.aac.shared.exception.ConflictException;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class InMemoryEdgeKioskEventRepository implements IEdgeKioskEventRepository {

	private final List<EdgeAttendanceEvent> store = new CopyOnWriteArrayList<>();

	@Override
	public Optional<EdgeAttendanceEvent> findByEventId(String eventId) {
		return store.stream()
				.filter(e -> eventId != null && eventId.equals(e.eventId()))
				.findFirst();
	}

	@Override
	public Optional<EdgeAttendanceEvent> findByTransactionIdAndSequence(String transactionId, int sequence) {
		return store.stream()
				.filter(e -> transactionId != null
						&& transactionId.equals(e.transactionId())
						&& e.sequence() == sequence)
				.findFirst();
	}

	@Override
	public synchronized EdgeAttendanceEvent save(EdgeAttendanceEvent event) {
		boolean conflict = store.stream().anyMatch(e ->
				(event.eventId() != null && event.eventId().equals(e.eventId()))
						|| (event.transactionId() != null
						&& event.transactionId().equals(e.transactionId())
						&& event.sequence() == e.sequence()));
		if (conflict) {
			throw new ConflictException("EVENT_CONFLICT: Edge event id or (transactionId, sequence) already exists");
		}
		store.add(event);
		return event;
	}

	@Override
	public List<EdgeAttendanceEvent> findRecent(int limit) {
		int safeLimit = Math.min(Math.max(limit, 1), 500);
		return store.stream()
				.sorted(Comparator.comparing(EdgeAttendanceEvent::occurredAt,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.limit(safeLimit)
				.toList();
	}
}
