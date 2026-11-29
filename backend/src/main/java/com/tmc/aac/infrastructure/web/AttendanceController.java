package com.tmc.aac.infrastructure.web;

import com.tmc.aac.attendance.application.AttendanceQueryService;
import com.tmc.aac.attendance.application.CheckInUseCase;
import com.tmc.aac.attendance.domain.AttendanceEventView;
import com.tmc.aac.attendance.domain.ScanCommand;
import com.tmc.aac.attendance.domain.ScanResult;
import com.tmc.aac.identity.application.QrTokenIssuanceService;
import com.tmc.aac.identity.domain.IssuedQrToken;
import com.tmc.aac.identity.domain.QrTokenFormat;
import com.tmc.aac.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/attendance", "/api/attendance"})
@Tag(name = "Attendance", description = "QR scan validation, turnstile unlock, and append-only attendance logging")
public class AttendanceController {

	private final CheckInUseCase checkInUseCase;
	private final AttendanceQueryService attendanceQueryService;
	private final QrTokenIssuanceService qrTokenIssuanceService;

	public AttendanceController(
			CheckInUseCase checkInUseCase,
			AttendanceQueryService attendanceQueryService,
			QrTokenIssuanceService qrTokenIssuanceService) {
		this.checkInUseCase = checkInUseCase;
		this.attendanceQueryService = attendanceQueryService;
		this.qrTokenIssuanceService = qrTokenIssuanceService;
	}

	@GetMapping("/events")
	@Operation(summary = "List recent enriched attendance events with optional employee filter")
	public ApiResponse<List<AttendanceEventView>> recent(
			@RequestParam(defaultValue = "50") int limit,
			@RequestParam(required = false) String employeeCode) {
		return ApiResponse.ok(attendanceQueryService.listRecent(limit, employeeCode));
	}

	@PostMapping("/scan")
	@Operation(summary = "Validate dynamic QR, enforce shift & anti-passback, unlock turnstile, and persist attendance")
	public ApiResponse<ScanResult> scan(@Valid @RequestBody ScanRequest request) {
		// Online path: never trust a client-supplied offline flag (it would skip anti-passback).
		ScanCommand onlineCommand = new ScanCommand(
				request.qrPayload(),
				request.gateCode(),
				request.transactionId(),
				request.occurredAt(),
				false
		);
		ScanResult result = checkInUseCase.recordScan(onlineCommand);
		return ApiResponse.ok("Attendance recorded and turnstile unlocked", result);
	}

	@PostMapping("/sync")
	@Operation(summary = "Sync offline Store-and-Forward attendance scan from Edge Kiosk")
	public ApiResponse<ScanResult> syncOffline(@Valid @RequestBody ScanRequest request) {
		ScanCommand syncCommand = new ScanCommand(
				request.qrPayload(),
				request.gateCode(),
				request.transactionId(),
				request.occurredAt(),
				true
		);
		ScanResult result = checkInUseCase.recordScan(syncCommand);
		return ApiResponse.ok("Offline attendance event synced", result);
	}

	@GetMapping("/qr-token")
	@Operation(summary = "Generate a signed Dynamic QR payload for an employee (Edge v1 default or JSON)")
	public ApiResponse<IssuedQrToken> generateQrToken(
			@RequestParam(defaultValue = "EMP001") String employeeCode,
			@RequestParam(defaultValue = "edge") String format) {
		QrTokenFormat tokenFormat = QrTokenFormat.fromParam(format);
		return ApiResponse.ok(qrTokenIssuanceService.issueToken(employeeCode, tokenFormat));
	}
}
