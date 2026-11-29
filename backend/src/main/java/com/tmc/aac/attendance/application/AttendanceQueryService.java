package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.AttendanceEvent;
import com.tmc.aac.attendance.domain.AttendanceEventView;
import com.tmc.aac.attendance.port.IAttendanceRepository;
import com.tmc.aac.gate.domain.GateStation;
import com.tmc.aac.gate.port.IGateRepository;
import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.port.IEmployeeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Read-side service projecting enriched attendance events for Web Portal monitoring tables.
 */
@Service
public class AttendanceQueryService {

	private final IAttendanceRepository attendanceRepository;
	private final IEmployeeRepository employeeRepository;
	private final IGateRepository gateRepository;

	public AttendanceQueryService(
			IAttendanceRepository attendanceRepository,
			IEmployeeRepository employeeRepository,
			IGateRepository gateRepository) {
		this.attendanceRepository = attendanceRepository;
		this.employeeRepository = employeeRepository;
		this.gateRepository = gateRepository;
	}

	@Transactional(readOnly = true)
	public List<AttendanceEventView> listRecent(int limit, String employeeCode) {
		int safeLimit = Math.min(Math.max(limit, 1), 500);
		List<AttendanceEvent> events;
		if (employeeCode != null && !employeeCode.isBlank()) {
			Optional<Employee> employee = employeeRepository.findByEmployeeCode(employeeCode.trim());
			if (employee.isEmpty()) {
				return List.of();
			}
			events = attendanceRepository.findRecentByEmployeeId(employee.get().getId(), safeLimit);
		} else {
			events = attendanceRepository.findRecent(safeLimit);
		}

		if (events.isEmpty()) {
			return List.of();
		}

		Map<UUID, Employee> employeesById = employeeRepository.findAll().stream()
				.collect(Collectors.toMap(Employee::getId, Function.identity(), (a, b) -> a));
		Map<UUID, GateStation> gatesById = gateRepository.findAll().stream()
				.collect(Collectors.toMap(GateStation::getId, Function.identity(), (a, b) -> a));

		return events.stream()
				.map(event -> toView(event, employeesById.get(event.getEmployeeId()), gatesById.get(event.getGateId())))
				.toList();
	}

	private static AttendanceEventView toView(
			AttendanceEvent event,
			Employee employee,
			GateStation gate) {
		String factoryCode = gate != null
				? gate.getFactoryCode()
				: (employee != null ? employee.getFactoryCode() : null);
		return new AttendanceEventView(
				event.getId(),
				event.getTransactionId(),
				event.getEmployeeId(),
				employee != null ? employee.getEmployeeCode() : null,
				employee != null ? employee.getFullName() : null,
				event.getGateId(),
				gate != null ? gate.getCode() : null,
				gate != null ? gate.getName() : null,
				factoryCode,
				event.getDirection(),
				event.getStatus(),
				event.getOccurredAt()
		);
	}
}
