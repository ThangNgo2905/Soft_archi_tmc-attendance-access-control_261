package com.tmc.aac.infrastructure.web;

import com.tmc.aac.attendance.domain.EdgeCacheSnapshot;
import com.tmc.aac.attendance.domain.EdgeEmployeeAccess;

import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Raw wire DTO matching Edge Kiosk HttpCoreAdapter CacheSnapshot contract.
 */
public record EdgeCacheResponse(long version, List<EdgeEmployeeResponse> employees) {

	public static EdgeCacheResponse fromDomain(EdgeCacheSnapshot snapshot) {
		List<EdgeEmployeeResponse> items = snapshot.employees().stream()
				.map(EdgeEmployeeResponse::fromDomain)
				.toList();
		return new EdgeCacheResponse(snapshot.version(), items);
	}

	public record EdgeEmployeeResponse(
			String employeeId,
			String factoryId,
			String keyId,
			String secret,
			boolean active,
			String shiftStart,
			String shiftEnd
	) {

		public static EdgeEmployeeResponse fromDomain(EdgeEmployeeAccess employee) {
			return new EdgeEmployeeResponse(
					employee.employeeId(),
					employee.factoryId(),
					employee.keyId(),
					employee.secret(),
					employee.active(),
					DateTimeFormatter.ISO_LOCAL_TIME.format(employee.shiftStart()),
					DateTimeFormatter.ISO_LOCAL_TIME.format(employee.shiftEnd())
			);
		}
	}
}
