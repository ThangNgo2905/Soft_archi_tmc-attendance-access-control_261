package com.tmc.aac.infrastructure.persistence;

import com.tmc.aac.attendance.domain.AttendanceDirection;
import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.attendance.port.IAttendanceRepository;
import com.tmc.aac.gate.domain.GateStation;
import com.tmc.aac.gate.port.IGateRepository;
import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.attendance.domain.FactoryCodeMapper;
import com.tmc.aac.attendance.port.IEdgeAttendanceProjectionPort;
import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.port.IEmployeeRepository;
import com.tmc.aac.shared.exception.ConflictException;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Projects confirmed Edge Kiosk attendance events into the central append-only attendance_events log.
 */
@Component
public class EdgeToAttendanceProjectionAdapter implements IEdgeAttendanceProjectionPort {

	private final IAttendanceRepository attendanceRepository;
	private final IEmployeeRepository employeeRepository;
	private final IGateRepository gateRepository;

	public EdgeToAttendanceProjectionAdapter(
			IAttendanceRepository attendanceRepository,
			IEmployeeRepository employeeRepository,
			IGateRepository gateRepository) {
		this.attendanceRepository = attendanceRepository;
		this.employeeRepository = employeeRepository;
		this.gateRepository = gateRepository;
	}

	@Override
	public void project(EdgeAttendanceEvent event) {
		if (event == null || !"OPEN_CONFIRMED".equals(event.state())) {
			return;
		}
		if (attendanceRepository.findByTransactionId(event.transactionId()).isPresent()) {
			return;
		}

		Optional<Employee> employee = employeeRepository.findByEmployeeCode(event.employeeId());
		if (employee.isEmpty()) {
			return;
		}

		Optional<GateStation> gate = resolveGate(event);
		if (gate.isEmpty()) {
			return;
		}

		AttendanceEvent projected = new AttendanceEvent();
		projected.setId(UUID.randomUUID());
		projected.setTransactionId(event.transactionId());
		projected.setEmployeeId(employee.get().getId());
		projected.setGateId(gate.get().getId());
		projected.setDirection(mapDirection(event.direction()));
		projected.setNonce(null);
		projected.setStatus("OFFLINE_UNVERIFIED".equals(event.verificationMode())
				? AttendanceStatus.SYNCED_OFFLINE
				: AttendanceStatus.GRANTED);
		projected.setOccurredAt(event.occurredAt());

		try {
			attendanceRepository.save(projected);
		} catch (ConflictException ignored) {
			// Concurrent delivery of the same transaction already projected this row.
		}
	}

	private Optional<GateStation> resolveGate(EdgeAttendanceEvent event) {
		Optional<GateStation> exact = gateRepository.findByCode(event.gateId());
		if (exact.isPresent()) {
			return exact;
		}
		AttendanceDirection targetDirection = mapDirection(event.direction());
		return gateRepository.findAll().stream()
				.filter(GateStation::isActive)
				.filter(g -> FactoryCodeMapper.matchesFactory(g.getFactoryCode(), event.factoryId()))
				.filter(g -> g.getDirection() != null && g.getDirection().name().equals(targetDirection.name()))
				.findFirst();
	}

	private static AttendanceDirection mapDirection(String rawDirection) {
		return "OUT".equalsIgnoreCase(rawDirection) ? AttendanceDirection.OUT : AttendanceDirection.IN;
	}
}
