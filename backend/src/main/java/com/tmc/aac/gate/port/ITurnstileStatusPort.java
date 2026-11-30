package com.tmc.aac.gate.port;

import com.tmc.aac.gate.domain.TurnstileStatus;

/**
 * Query port for inspecting turnstile command outcomes by transaction ID (ISP).
 */
public interface ITurnstileStatusPort {

	TurnstileStatus queryStatus(String transactionId);
}
