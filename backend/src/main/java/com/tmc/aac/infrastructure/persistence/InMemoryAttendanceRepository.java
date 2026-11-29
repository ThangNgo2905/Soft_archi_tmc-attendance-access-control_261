package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.port.IAttendanceRepository;
import com.tmc.aac.shared.exception.ConflictException;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

@Repository
public class InMemoryAttendanceRepository implements IAttendanceRepository {

	private final List<AttendanceEvent> store = new CopyOnWriteArrayList<>();

	@Override
	public List<AttendanceEvent> findRecent(int limit) {
		int safeLimit = Math.min(Math.max(limit, 1), 500);
		return store.stream()
				.sorted(Comparator.comparing(AttendanceEvent::getOccurredAt,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.limit(safeLimit)
				.toList();
	}

	@Override
	public List<AttendanceEvent> findRecentByEmployeeId(UUID employeeId, int limit) {
		if (employeeId == null) {
			return List.of();
		}
		int safeLimit = Math.min(Math.max(limit, 1), 500);
		return store.stream()
				.filter(e -> employeeId.equals(e.getEmployeeId()))
				.sorted(Comparator.comparing(AttendanceEvent::getOccurredAt,
						Comparator.nullsLast(Comparator.reverseOrder())))
				.limit(safeLimit)
				.toList();
	}

	@Override
	public synchronized AttendanceEvent save(AttendanceEvent event) {
		boolean duplicate = store.stream().anyMatch(e ->
				(event.getNonce() != null && event.getNonce().equals(e.getNonce()))
						|| (event.getTransactionId() != null && event.getTransactionId().equals(e.getTransactionId())));
		if (duplicate) {
			throw new ConflictException("REPLAY_NONCE_DETECTED: QR token or transaction has already been used");
		}
		if (event.getId() == null) {
			event.setId(UUID.randomUUID());
		}
		store.add(event);
		return event;
	}

	@Override
	public boolean existsByNonce(String nonce) {
		return nonce != null && store.stream()
				.anyMatch(e -> nonce.equals(e.getNonce()));
	}

	@Override
	public Optional<AttendanceEvent> findByTransactionId(String transactionId) {
		return store.stream()
				.filter(e -> transactionId != null && transactionId.equals(e.getTransactionId()))
				.findFirst();
	}

	@Override
	public Optional<AttendanceEvent> findLatestByEmployeeId(UUID employeeId) {
		return store.stream()
				.filter(e -> employeeId != null && employeeId.equals(e.getEmployeeId()))
				.max(Comparator.comparing(AttendanceEvent::getOccurredAt,
						Comparator.nullsFirst(Comparator.naturalOrder())));
	}
}
