package com.tmc.aac.attendance.domain;

import java.util.List;

/**
 * Versioned employee access cache snapshot consumed by Edge Kiosk devices.
 */
public record EdgeCacheSnapshot(long version, List<EdgeEmployeeAccess> employees) {
}
