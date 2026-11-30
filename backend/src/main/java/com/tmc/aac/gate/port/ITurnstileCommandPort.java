package com.tmc.aac.gate.port;

/**
 * Command port for sending physical turnstile unlock requests (ISP).
 */
public interface ITurnstileCommandPort {

	boolean unlock(String gateId, String transactionId);
}
