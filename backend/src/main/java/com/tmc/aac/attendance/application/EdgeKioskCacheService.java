package com.tmc.aac.attendance.application;

import com.tmc.aac.attendance.domain.EdgeCacheSettings;
import com.tmc.aac.attendance.domain.EdgeCacheSnapshot;
import com.tmc.aac.attendance.domain.EdgeEmployeeAccess;
import com.tmc.aac.attendance.domain.FactoryCodeMapper;
import com.tmc.aac.identity.domain.Employee;
import com.tmc.aac.identity.port.IEmployeeRepository;
import com.tmc.aac.shift.domain.ShiftPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Builds versioned employee access cache snapshots for Edge Kiosk lanes.
 */
@Service
public class EdgeKioskCacheService {

	private static final String DEMO_KEY_ID = "demo-key-v1";
	private static final String DEMO_SECRET = "demo-only-not-a-production-secret";
	private static final long BASE_CACHE_VERSION = 10L;

	private final IEmployeeRepository employeeRepository;
	private final ShiftPolicy shiftPolicy;
	private final EdgeCacheSettings settings;

	public EdgeKioskCacheService(
			IEmployeeRepository employeeRepository,
			ShiftPolicy shiftPolicy,
			EdgeCacheSettings settings) {
		this.employeeRepository = employeeRepository;
		this.shiftPolicy = shiftPolicy;
		this.settings = settings;
	}

	@Transactional(readOnly = true)
	public EdgeCacheSnapshot buildSnapshot(String factoryId) {
		String targetFactory = (factoryId == null || factoryId.isBlank()) ? "BD" : factoryId.trim();
		List<Employee> dbEmployees = employeeRepository.findAll();

		List<EdgeEmployeeAccess> combined = new ArrayList<>(dbEmployees.size() + 5);
		Set<String> seenCodes = new HashSet<>();

		for (Employee emp : dbEmployees) {
			String mappedFactory = FactoryCodeMapper.resolveForEdgeCache(emp.getFactoryCode(), targetFactory);
			combined.add(new EdgeEmployeeAccess(
					emp.getEmployeeCode(),
					mappedFactory,
					settings.keyId(),
					settings.hmacSecret(),
					emp.isActive(),
					shiftPolicy.getShiftStart(),
					shiftPolicy.getShiftEnd()
			));
			seenCodes.add(emp.getEmployeeCode());
		}

		if (settings.includeDemoEmployees()) {
			appendDemoEmployees(combined, seenCodes, targetFactory);
		}

		long version = BASE_CACHE_VERSION + dbEmployees.size();
		return new EdgeCacheSnapshot(version, List.copyOf(combined));
	}

	private static void appendDemoEmployees(
			List<EdgeEmployeeAccess> target,
			Set<String> seenCodes,
			String targetFactory) {
		List<EdgeEmployeeAccess> demoFixtures = List.of(
				new EdgeEmployeeAccess("DEMO-001", targetFactory, DEMO_KEY_ID, DEMO_SECRET, true, LocalTime.MIN, LocalTime.MAX),
				new EdgeEmployeeAccess("DEMO-002", targetFactory, DEMO_KEY_ID, DEMO_SECRET, true, LocalTime.MIN, LocalTime.MIN),
				new EdgeEmployeeAccess("DEMO-003", targetFactory, DEMO_KEY_ID, DEMO_SECRET, false, LocalTime.MIN, LocalTime.MAX),
				new EdgeEmployeeAccess("DEMO-004", targetFactory, DEMO_KEY_ID, DEMO_SECRET, true, LocalTime.MIN, LocalTime.MAX),
				new EdgeEmployeeAccess("DEMO-OTHER", "OTHER", DEMO_KEY_ID, DEMO_SECRET, true, LocalTime.MIN, LocalTime.MAX)
		);
		for (EdgeEmployeeAccess demo : demoFixtures) {
			if (seenCodes.add(demo.employeeId())) {
				target.add(demo);
			}
		}
	}
}
