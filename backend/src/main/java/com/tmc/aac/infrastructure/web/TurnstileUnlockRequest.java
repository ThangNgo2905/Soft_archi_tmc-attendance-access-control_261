package com.tmc.aac.infrastructure.web;

import jakarta.validation.constraints.NotBlank;

public record TurnstileUnlockRequest(
		@NotBlank String gateId,
		@NotBlank String transactionId
) {
}
