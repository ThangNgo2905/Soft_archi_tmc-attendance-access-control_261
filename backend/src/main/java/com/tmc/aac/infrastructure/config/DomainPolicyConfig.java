package com.tmc.aac.infrastructure.config;

import com.tmc.aac.attendance.domain.AntiPassbackPolicy;
import com.tmc.aac.attendance.domain.EdgeCacheSettings;
import com.tmc.aac.attendance.domain.OfflineSyncTimestampPolicy;
import com.tmc.aac.identity.domain.QrVerifier;
import com.tmc.aac.shift.domain.ShiftPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Spring configuration binding external properties into pure domain policies and settings.
 */
@Configuration
public class DomainPolicyConfig {

	@Bean
	Clock systemClock() {
		return Clock.systemUTC();
	}

	@Bean
	QrVerifier qrVerifier(
			@Value("${tmc.qr.hmac-secret}") String hmacSecret,
			@Value("${tmc.qr.key-id:tmc-key-v1}") String qrKeyId,
			@Value("${tmc.qr.ttl-seconds:30}") long ttlSeconds,
			@Value("${tmc.qr.clock-skew-seconds:5}") long clockSkewSeconds,
			@Value("${tmc.qr.allow-unsigned-dev:false}") boolean allowUnsignedDev) {
		return new QrVerifier(hmacSecret, qrKeyId, ttlSeconds, clockSkewSeconds, allowUnsignedDev);
	}

	@Bean
	ShiftPolicy shiftPolicy(
			@Value("${tmc.shift.start:00:00:00}") String shiftStart,
			@Value("${tmc.shift.end:23:59:59.999999999}") String shiftEnd,
			@Value("${tmc.shift.zone:Asia/Ho_Chi_Minh}") String shiftZone) {
		return new ShiftPolicy(LocalTime.parse(shiftStart), LocalTime.parse(shiftEnd), ZoneId.of(shiftZone));
	}

	@Bean
	AntiPassbackPolicy antiPassbackPolicy(
			@Value("${tmc.attendance.anti-passback-enabled:true}") boolean enabled) {
		return new AntiPassbackPolicy(enabled);
	}

	@Bean
	OfflineSyncTimestampPolicy offlineSyncTimestampPolicy(
			@Value("${tmc.attendance.max-offline-age-hours:24}") long maxOfflineAgeHours,
			@Value("${tmc.qr.clock-skew-seconds:5}") long clockSkewSeconds) {
		return new OfflineSyncTimestampPolicy(
				Duration.ofHours(maxOfflineAgeHours),
				Duration.ofSeconds(clockSkewSeconds));
	}

	@Bean
	EdgeCacheSettings edgeCacheSettings(
			@Value("${tmc.qr.key-id:tmc-key-v1}") String qrKeyId,
			@Value("${tmc.qr.hmac-secret}") String hmacSecret,
			@Value("${tmc.edge.include-demo-employees:true}") boolean includeDemoEmployees) {
		return new EdgeCacheSettings(qrKeyId, hmacSecret, includeDemoEmployees);
	}
}
