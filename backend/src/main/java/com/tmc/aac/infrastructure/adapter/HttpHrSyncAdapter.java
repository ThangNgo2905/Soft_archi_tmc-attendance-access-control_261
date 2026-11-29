package com.tmc.aac.infrastructure.adapter;

import com.tmc.aac.hrsync.port.IHrSyncPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class HttpHrSyncAdapter implements IHrSyncPort {

	private final RestClient restClient;

	@Autowired
	public HttpHrSyncAdapter(
			RestClient.Builder builder,
			@Value("${tmc.integration.hr.base-url}") String baseUrl,
			@Value("${tmc.integration.hr.connect-timeout-ms:2000}") long connectTimeoutMs,
			@Value("${tmc.integration.hr.read-timeout-ms:5000}") long readTimeoutMs) {
		this(buildRestClient(builder, baseUrl, connectTimeoutMs, readTimeoutMs));
	}

	HttpHrSyncAdapter(RestClient restClient) {
		this.restClient = restClient;
	}

	private static RestClient buildRestClient(
			RestClient.Builder builder,
			String baseUrl,
			long connectTimeoutMs,
			long readTimeoutMs) {
		SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
		requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
		requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
		return builder
				.baseUrl(baseUrl)
				.requestFactory(requestFactory)
				.build();
	}

	@Override
	public int syncAttendance(List<Map<String, Object>> records) {
		Map<?, ?> body = restClient.post()
				.uri("/api/hr/sync")
				.body(Map.of("records", records))
				.retrieve()
				.body(Map.class);
		if (body == null || body.get("count") == null) {
			return 0;
		}
		return ((Number) body.get("count")).intValue();
	}
}
