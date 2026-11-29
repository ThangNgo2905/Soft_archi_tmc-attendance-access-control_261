package com.tmc.aac.infrastructure.web;

import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public record HrSyncRequest(
		@NotNull List<Map<String, Object>> records
) {
}
