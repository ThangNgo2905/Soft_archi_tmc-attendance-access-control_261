package com.tmc.aac.hrsync.port;

import java.util.List;
import java.util.Map;

public interface IHrSyncPort {

	int syncAttendance(List<Map<String, Object>> records);
}
