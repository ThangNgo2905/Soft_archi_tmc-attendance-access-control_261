package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.attendance.domain.EdgeBatchAck;
import com.tmc.aac.attendance.port.IEdgeAttendanceProjectionPort;
import com.tmc.aac.attendance.port.IEdgeKioskEventRepository;
import com.tmc.aac.shared.exception.BadRequestException;
import com.tmc.aac.shared.exception.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Ingests idempotent Edge Kiosk attendance event batches into Core persistence.
 */
@Service
public class EdgeKioskSyncService {

	private static final int MAX_BATCH_SIZE = 100;

	private final IEdgeKioskEventRepository eventRepository;
	private final IEdgeAttendanceProjectionPort projectionPort;

	public EdgeKioskSyncService(
			IEdgeKioskEventRepository eventRepository,
			IEdgeAttendanceProjectionPort projectionPort) {
		this.eventRepository = eventRepository;
		this.projectionPort = projectionPort;
	}

	@Transactional
	public EdgeBatchAck ingestBatch(List<EdgeAttendanceEvent> events) {
		if (events == null) {
			throw new BadRequestException("EVENTS_REQUIRED: events list must not be null");
		}
		if (events.size() > MAX_BATCH_SIZE) {
			throw new BadRequestException("BATCH_TOO_LARGE: Maximum " + MAX_BATCH_SIZE + " events per batch");
		}

		List<String> acknowledged = new ArrayList<>(events.size());
		for (EdgeAttendanceEvent event : events) {
			validateEvent(event);

			Optional<EdgeAttendanceEvent> existingById = eventRepository.findByEventId(event.eventId());
			if (existingById.isPresent()) {
				if (existingById.get().hasSameContent(event)) {
					acknowledged.add(event.eventId());
					continue;
				}
				throw new ConflictException("EVENT_ID_CONFLICT: Conflicting payload for eventId " + event.eventId());
			}

			Optional<EdgeAttendanceEvent> existingByTxSeq =
					eventRepository.findByTransactionIdAndSequence(event.transactionId(), event.sequence());
			if (existingByTxSeq.isPresent()) {
				throw new ConflictException(
						"EVENT_SEQUENCE_CONFLICT: Conflicting event for transaction "
								+ event.transactionId() + " sequence " + event.sequence());
			}

			EdgeAttendanceEvent saved = eventRepository.save(event);
			projectionPort.project(saved);
			acknowledged.add(saved.eventId());
		}

		return new EdgeBatchAck(List.copyOf(acknowledged));
	}

	@Transactional(readOnly = true)
	public List<EdgeAttendanceEvent> listRecentEvents(int limit) {
		return eventRepository.findRecent(limit);
	}

	private static void validateEvent(EdgeAttendanceEvent event) {
		if (event == null
				|| isBlank(event.eventId())
				|| isBlank(event.transactionId())
				|| event.sequence() < 0
				|| isBlank(event.kioskId())
				|| isBlank(event.factoryId())
				|| isBlank(event.gateId())
				|| isBlank(event.employeeId())
				|| !isValidDirection(event.direction())
				|| isBlank(event.state())
				|| isBlank(event.verificationMode())
				|| event.reason() == null
				|| event.occurredAt() == null
				|| event.updatedAt() == null) {
			throw new BadRequestException("INVALID_EDGE_EVENT: Malformed Edge attendance event");
		}
	}

	private static boolean isValidDirection(String direction) {
		return "IN".equals(direction) || "OUT".equals(direction);
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
