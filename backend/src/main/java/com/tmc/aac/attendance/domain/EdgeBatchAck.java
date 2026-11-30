package com.tmc.aac.attendance.domain;

import java.util.List;

/**
 * Batch ingestion acknowledgement listing durably persisted event IDs.
 */
public record EdgeBatchAck(List<String> acknowledgedEventIds) {
}
