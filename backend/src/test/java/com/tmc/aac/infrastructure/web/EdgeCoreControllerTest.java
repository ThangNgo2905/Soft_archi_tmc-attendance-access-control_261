package com.tmc.aac.infrastructure.web;

import com.tmc.aac.attendance.application.EdgeKioskCacheService;
import com.tmc.aac.attendance.application.EdgeKioskSyncService;
import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.attendance.domain.EdgeBatchAck;
import com.tmc.aac.attendance.domain.EdgeCacheSnapshot;
import com.tmc.aac.attendance.domain.EdgeEmployeeAccess;
import com.tmc.aac.gate.application.EdgeKioskHeartbeatService;
import com.tmc.aac.gate.domain.EdgeHeartbeat;
import com.tmc.aac.shared.exception.ConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EdgeCoreControllerTest {

	private EdgeKioskCacheService cacheService;
	private EdgeKioskSyncService syncService;
	private EdgeKioskHeartbeatService heartbeatService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		cacheService = mock(EdgeKioskCacheService.class);
		syncService = mock(EdgeKioskSyncService.class);
		heartbeatService = mock(EdgeKioskHeartbeatService.class);
		mockMvc = MockMvcBuilders
				.standaloneSetup(new EdgeCoreController(cacheService, syncService, heartbeatService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void cacheEndpointReturnsRawSnapshotWithIsoLocalTimeStrings() throws Exception {
		EdgeCacheSnapshot snapshot = new EdgeCacheSnapshot(13L, List.of(
				new EdgeEmployeeAccess("EMP001", "BD", "tmc-key-v1", "secret", true, LocalTime.MIN, LocalTime.MAX)
		));
		when(cacheService.buildSnapshot("BD")).thenReturn(snapshot);

		mockMvc.perform(get("/api/v1/cache").param("factoryId", "BD"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").doesNotExist())
				.andExpect(jsonPath("$.version").value(13))
				.andExpect(jsonPath("$.employees[0].employeeId").value("EMP001"))
				.andExpect(jsonPath("$.employees[0].shiftStart").value("00:00:00"))
				.andExpect(jsonPath("$.employees[0].shiftEnd").value("23:59:59.999999999"));
	}

	@Test
	void eventsBatchReturnsRawBatchAckAndPropagates409Conflict() throws Exception {
		when(syncService.ingestBatch(anyList())).thenReturn(new EdgeBatchAck(List.of("ev-1")));

		String payload = """
				{
				  "events": [{
				    "eventId": "ev-1",
				    "transactionId": "tx-1",
				    "sequence": 1,
				    "kioskId": "BD-IN-01",
				    "factoryId": "BD",
				    "gateId": "BD-GATE-01",
				    "employeeId": "EMP001",
				    "direction": "IN",
				    "state": "OPEN_CONFIRMED",
				    "verificationMode": "REGISTRY_VERIFIED",
				    "reason": "OPEN_CONFIRMED",
				    "occurredAt": "2026-11-29T10:00:00Z",
				    "updatedAt": "2026-11-29T10:00:00Z"
				  }]
				}
				""";

		mockMvc.perform(post("/api/v1/events/batch")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").doesNotExist())
				.andExpect(jsonPath("$.acknowledgedEventIds[0]").value("ev-1"));

		when(syncService.ingestBatch(anyList())).thenThrow(new ConflictException("EVENT_ID_CONFLICT"));
		mockMvc.perform(post("/api/v1/events/batch")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void heartbeatReturnsRawBooleanTrue() throws Exception {
		doNothing().when(heartbeatService).recordHeartbeat(any(EdgeHeartbeat.class));

		String payload = """
				{
				  "kioskId": "BD-IN-01",
				  "factoryId": "BD",
				  "gateId": "BD-GATE-01",
				  "direction": "IN",
				  "pendingEvents": 0,
				  "at": "2026-11-29T10:00:00Z"
				}
				""";

		mockMvc.perform(post("/api/v1/heartbeat")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isOk())
				.andExpect(content().string("true"));
	}

	@Test
	void edgeInspectionEndpointsUseApiResponseEnvelope() throws Exception {
		Instant ts = Instant.parse("2026-11-29T10:00:00Z");
		when(heartbeatService.listKiosks()).thenReturn(List.of(
				new EdgeHeartbeat("BD-IN-01", "BD", "BD-GATE-01", "IN", 2, ts)));
		when(syncService.listRecentEvents(10)).thenReturn(List.of(
				new EdgeAttendanceEvent("ev-1", "tx-1", 1, "BD-IN-01", "BD", "BD-GATE-01",
						"EMP001", "IN", "OPEN_CONFIRMED", "REGISTRY_VERIFIED", "OPEN_CONFIRMED", ts, ts)));

		mockMvc.perform(get("/api/v1/edge/kiosks"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].kioskId").value("BD-IN-01"));

		mockMvc.perform(get("/api/v1/edge/events").param("limit", "10"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].eventId").value("ev-1"));
	}
}
