package com.tmc.aac.infrastructure.web;

import com.tmc.aac.gate.application.GateService;
import com.tmc.aac.gate.domain.TurnstileStatus;
import com.tmc.aac.hrsync.application.HrSyncService;
import com.tmc.aac.shared.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/integration")
@Tag(name = "Integration", description = "HR and turnstile adapters")
public class IntegrationController {

	private final GateService gateService;
	private final HrSyncService hrSyncService;

	public IntegrationController(GateService gateService, HrSyncService hrSyncService) {
		this.gateService = gateService;
		this.hrSyncService = hrSyncService;
	}

	@PostMapping("/turnstile/unlock")
	@Operation(summary = "Proxy unlock call to turnstile mock/API")
	public ApiResponse<Map<String, Object>> unlock(@Valid @RequestBody TurnstileUnlockRequest request) {
		boolean ok = gateService.unlockGate(request.gateId(), request.transactionId());
		return ApiResponse.ok(Map.of("unlocked", ok));
	}

	@GetMapping("/turnstile/status/{transactionId}")
	@Operation(summary = "Query turnstile command status by transaction ID")
	public ApiResponse<Map<String, Object>> turnstileStatus(@PathVariable String transactionId) {
		TurnstileStatus status = gateService.queryTurnstileStatus(transactionId);
		return ApiResponse.ok(Map.of("transactionId", transactionId, "status", status));
	}

	@PostMapping("/hr/sync")
	@Operation(summary = "Push attendance batch to HR mock/API")
	public ApiResponse<Map<String, Object>> syncHr(@Valid @RequestBody HrSyncRequest request) {
		int count = hrSyncService.pushAttendanceToHr(request.records());
		return ApiResponse.ok(Map.of("count", count));
	}
}
