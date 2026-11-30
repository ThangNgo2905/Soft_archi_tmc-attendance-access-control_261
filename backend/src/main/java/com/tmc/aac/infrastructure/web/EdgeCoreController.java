package com.tmc.aac.infrastructure.web;

import com.tmc.aac.attendance.application.EdgeKioskCacheService;
import com.tmc.aac.attendance.application.EdgeKioskSyncService;
import com.tmc.aac.attendance.domain.EdgeAttendanceEvent;
import com.tmc.aac.attendance.domain.EdgeBatchAck;
import com.tmc.aac.gate.application.EdgeKioskHeartbeatService;
import com.tmc.aac.gate.domain.EdgeHeartbeat;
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
@RequestMapping("/api/v1")
@Tag(name = "Edge Core", description = "Edge Kiosk Core ingestion, employee cache snapshot, and heartbeat endpoints")
public class EdgeCoreController {

	private final EdgeKioskCacheService cacheService;
	private final EdgeKioskSyncService syncService;
	private final EdgeKioskHeartbeatService heartbeatService;

	public EdgeCoreController(
			EdgeKioskCacheService cacheService,
			EdgeKioskSyncService syncService,
			EdgeKioskHeartbeatService heartbeatService) {
		this.cacheService = cacheService;
		this.syncService = syncService;
		this.heartbeatService = heartbeatService;
	}

	@PostMapping("/events/batch")
	@Operation(summary = "Ingest an idempotent batch of Edge Kiosk attendance events (raw wire contract)")
	public EdgeBatchAck ingestBatch(@Valid @RequestBody EdgeEventBatchRequest request) {
		return syncService.ingestBatch(request.toDomainEvents());
	}

	@GetMapping("/cache")
	@Operation(summary = "Fetch employee access cache snapshot for an Edge Kiosk factory (raw wire contract)")
	public EdgeCacheResponse fetchCache(@RequestParam(defaultValue = "BD") String factoryId) {
		return EdgeCacheResponse.fromDomain(cacheService.buildSnapshot(factoryId));
	}

	@PostMapping("/heartbeat")
	@Operation(summary = "Receive periodic Edge Kiosk lane heartbeat (raw wire contract)")
	public boolean heartbeat(@Valid @RequestBody EdgeHeartbeatRequest request) {
		heartbeatService.recordHeartbeat(request.toDomain());
		return true;
	}

	@GetMapping("/edge/kiosks")
	@Operation(summary = "List registered Edge Kiosk lanes and their latest heartbeat status")
	public ApiResponse<List<EdgeHeartbeat>> listKiosks() {
		return ApiResponse.ok(heartbeatService.listKiosks());
	}

	@GetMapping("/edge/events")
	@Operation(summary = "List recent raw events ingested from Edge Kiosk lanes")
	public ApiResponse<List<EdgeAttendanceEvent>> listEdgeEvents(
			@RequestParam(defaultValue = "50") int limit) {
		return ApiResponse.ok(syncService.listRecentEvents(limit));
	}
}
