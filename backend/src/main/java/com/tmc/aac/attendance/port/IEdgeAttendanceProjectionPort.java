package com.tmc.aac.attendance.port;

import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;

public interface IEdgeAttendanceProjectionPort {

	void project(EdgeAttendanceEvent event);
}
