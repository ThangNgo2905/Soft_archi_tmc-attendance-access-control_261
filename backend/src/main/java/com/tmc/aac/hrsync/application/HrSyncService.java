package com.tmc.aac.hrsync.application;

import com.tmc.aac.hrsync.port.IHrSyncPort;
import com.tmc.aac.shared.exception.BadRequestException;
import com.tmc.aac.shared.exception.NotImplementedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Application service dedicated to transmitting reconciled attendance records to HR/Payroll.
 */
@Service
public class HrSyncService {

	private final IHrSyncPort hrSyncPort;

	public HrSyncService(IHrSyncPort hrSyncPort) {
		this.hrSyncPort = hrSyncPort;
	}

	public int pushAttendanceToHr(List<Map<String, Object>> records) {
		if (records == null) {
			throw new BadRequestException("RECORDS_REQUIRED: records must not be null");
		}
		return hrSyncPort.syncAttendance(records);
	}

	public void scheduleMonthlyExport() {
		throw new NotImplementedException("scheduled monthly HR export before 12:00 on day 1");
	}
}
