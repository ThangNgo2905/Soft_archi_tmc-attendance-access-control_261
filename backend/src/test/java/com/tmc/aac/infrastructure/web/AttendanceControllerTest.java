package com.tmc.aac.infrastructure.web;

import com.tmc.aac.attendance.application.AttendanceQueryService;
import com.tmc.aac.attendance.application.CheckInUseCase;
import com.tmc.aac.attendance.domain.AttendanceDirection;
import com.tmc.aac.attendance.domain.AttendanceEventView;
import com.tmc.aac.attendance.domain.AttendanceStatus;
import com.tmc.aac.attendance.domain.ScanCommand;
import com.tmc.aac.attendance.domain.ScanResult;
import com.tmc.aac.identity.application.QrTokenIssuanceService;
import com.tmc.aac.identity.domain.IssuedQrToken;
import com.tmc.aac.identity.domain.QrTokenFormat;
import com.tmc.aac.shared.exception.ConflictException;
import com.tmc.aac.shared.exception.InvalidQrException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AttendanceControllerTest {

	private CheckInUseCase checkInUseCase;
	private AttendanceQueryService attendanceQueryService;
	private QrTokenIssuanceService qrTokenIssuanceService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		checkInUseCase = mock(CheckInUseCase.class);
		attendanceQueryService = mock(AttendanceQueryService.class);
		qrTokenIssuanceService = mock(QrTokenIssuanceService.class);
		mockMvc = MockMvcBuilders
				.standaloneSetup(new AttendanceController(
						checkInUseCase,
						attendanceQueryService,
						qrTokenIssuanceService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void postApiAttendanceScanReturnsGrantedResult() throws Exception {
		ScanResult expected = new ScanResult(
				"tx-100",
				"EMP001",
				"Nguyen Van An",
				"GATE_BD_IN_01",
				"Binh Duong",
				AttendanceDirection.IN,
				AttendanceStatus.GRANTED,
				true,
				Instant.parse("2026-11-24T08:00:00Z")
		);
		when(checkInUseCase.recordScan(any(ScanCommand.class))).thenReturn(expected);

		mockMvc.perform(post("/api/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"qrPayload\":\"{}\",\"gateCode\":\"GATE_BD_IN_01\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.transactionId").value("tx-100"))
				.andExpect(jsonPath("$.data.turnstileOpened").value(true));
	}

	@Test
	void postApiV1AttendanceScanAlsoWorks() throws Exception {
		ScanResult expected = new ScanResult(
				"tx-101",
				"EMP001",
				"Nguyen Van An",
				"GATE_BD_IN_01",
				"Binh Duong",
				AttendanceDirection.IN,
				AttendanceStatus.GRANTED,
				true,
				Instant.parse("2026-11-24T08:00:00Z")
		);
		when(checkInUseCase.recordScan(any(ScanCommand.class))).thenReturn(expected);

		mockMvc.perform(post("/api/v1/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"qrPayload\":\"{}\",\"gateCode\":\"GATE_BD_IN_01\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.employeeCode").value("EMP001"));
	}

	@Test
	void invalidQrReturns401() throws Exception {
		when(checkInUseCase.recordScan(any(ScanCommand.class)))
				.thenThrow(new InvalidQrException("QR_EXPIRED: Dynamic QR token has expired"));

		mockMvc.perform(post("/api/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"qrPayload\":\"bad\",\"gateCode\":\"GATE_BD_IN_01\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void scanEndpointIgnoresClientOfflineFlag() throws Exception {
		mockMvc.perform(post("/api/v1/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"qrPayload\":\"{}\",\"gateCode\":\"GATE_BD_IN_01\",\"offlineSync\":true}"))
				.andExpect(status().isOk());

		ArgumentCaptor<ScanCommand> captor = ArgumentCaptor.forClass(ScanCommand.class);
		verify(checkInUseCase).recordScan(captor.capture());
		assertFalse(captor.getValue().offlineSync());
	}

	@Test
	void dataIntegrityViolationReturns409WithoutSqlDetails() throws Exception {
		when(checkInUseCase.recordScan(any(ScanCommand.class)))
				.thenThrow(new DataIntegrityViolationException("duplicate key violates unique constraint attendance_events_nonce_key"));

		mockMvc.perform(post("/api/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"qrPayload\":\"{}\",\"gateCode\":\"GATE_BD_IN_01\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value(not(containsString("constraint"))));
	}

	@Test
	void unexpectedErrorReturns500WithoutInternalMessage() throws Exception {
		when(checkInUseCase.recordScan(any(ScanCommand.class)))
				.thenThrow(new IllegalStateException("PSQLException: internal detail"));

		mockMvc.perform(post("/api/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"qrPayload\":\"{}\",\"gateCode\":\"GATE_BD_IN_01\"}"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.message").value("Unexpected error"));
	}

	@Test
	void antiPassbackReturns409() throws Exception {
		when(checkInUseCase.recordScan(any(ScanCommand.class)))
				.thenThrow(new ConflictException("ANTI_PASSBACK_VIOLATION: Consecutive IN scan is not allowed"));

		mockMvc.perform(post("/api/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"qrPayload\":\"{}\",\"gateCode\":\"GATE_BD_IN_01\"}"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void getEventsReturnsEnrichedAttendanceViews() throws Exception {
		AttendanceEventView view = new AttendanceEventView(
				UUID.fromString("11111111-1111-1111-1111-111111111010"),
				"tx-view-1",
				UUID.fromString("11111111-1111-1111-1111-111111111001"),
				"EMP001",
				"Nguyen Van An",
				UUID.fromString("22222222-2222-2222-2222-222222222001"),
				"GATE_BD_IN_01",
				"Cong Vao 01 - Binh Duong",
				"Binh Duong",
				AttendanceDirection.IN,
				AttendanceStatus.GRANTED,
				Instant.parse("2026-11-29T10:00:00Z")
		);
		when(attendanceQueryService.listRecent(10, "EMP001")).thenReturn(List.of(view));

		mockMvc.perform(get("/api/v1/attendance/events")
						.param("limit", "10")
						.param("employeeCode", "EMP001"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].employeeCode").value("EMP001"))
				.andExpect(jsonPath("$.data[0].employeeName").value("Nguyen Van An"))
				.andExpect(jsonPath("$.data[0].gateCode").value("GATE_BD_IN_01"))
				.andExpect(jsonPath("$.data[0].factoryCode").value("Binh Duong"));
	}

	@Test
	void getQrTokenReturnsIssuedMetadataAndPayload() throws Exception {
		IssuedQrToken token = new IssuedQrToken(
				"EMP001",
				"Nguyen Van An",
				"Binh Duong",
				"v1|EMP001|1795950000|1795950030|nonce-1|tmc-key-v1|sig",
				"{\"employeeId\":\"EMP001\"}",
				QrTokenFormat.EDGE_V1,
				"tmc-key-v1",
				Instant.parse("2026-11-29T10:00:00Z"),
				Instant.parse("2026-11-29T10:00:30Z"),
				30L
		);
		when(qrTokenIssuanceService.issueToken("EMP001", QrTokenFormat.EDGE_V1)).thenReturn(token);

		mockMvc.perform(get("/api/v1/attendance/qr-token")
						.param("employeeCode", "EMP001")
						.param("format", "edge"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.employeeCode").value("EMP001"))
				.andExpect(jsonPath("$.data.format").value("EDGE_V1"))
				.andExpect(jsonPath("$.data.keyId").value("tmc-key-v1"))
				.andExpect(jsonPath("$.data.ttlSeconds").value(30));
	}

	@Test
	void malformedJsonBodyReturns400() throws Exception {
		mockMvc.perform(post("/api/attendance/scan")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Malformed request body"));
	}

	@Test
	void invalidQueryParamTypeReturns400() throws Exception {
		mockMvc.perform(get("/api/v1/attendance/events")
						.param("limit", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Invalid parameter: limit"));
	}
}
