package com.tmc.aac.infrastructure.adapter;

import com.tmc.aac.gate.domain.TurnstileStatus;
import com.tmc.aac.gate.port.ITurnstileCommandPort;
import com.tmc.aac.gate.port.ITurnstileStatusPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Map;

/**
 * HTTP adapter implementing both command and status ports for the physical turnstile controller.
 */
@Component
public class HttpTurnstileAdapter implements ITurnstileCommandPort, ITurnstileStatusPort {

	private final RestClient restClient;

	@Autowired
	public HttpTurnstileAdapter(
			RestClient.Builder builder,
			@Value("${tmc.integration.turnstile.base-url}") String baseUrl,
			@Value("${tmc.integration.turnstile.connect-timeout-ms:500}") long connectTimeoutMs,
			@Value("${tmc.integration.turnstile.read-timeout-ms:1200}") long readTimeoutMs) {
		this(buildRestClient(builder, baseUrl, connectTimeoutMs, readTimeoutMs));
	}

	HttpTurnstileAdapter(RestClient restClient) {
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
	public boolean unlock(String gateId, String transactionId) {
		Map<?, ?> body = restClient.post()
				.uri("/api/turnstile/unlock")
				.body(Map.of("gateId", gateId, "transactionId", transactionId))
				.retrieve()
				.body(Map.class);
		return body != null && Boolean.TRUE.equals(body.get("success"));
	}

	@Override
	public TurnstileStatus queryStatus(String transactionId) {
		try {
			Map<?, ?> body = restClient.get()
					.uri("/api/v1/commands/{transactionId}", transactionId)
					.retrieve()
					.body(Map.class);
			if (body == null || body.get("outcome") == null) {
				return TurnstileStatus.OPEN_UNKNOWN;
			}
			return TurnstileStatus.valueOf(body.get("outcome").toString());
		} catch (HttpClientErrorException.NotFound ex) {
			return TurnstileStatus.NOT_FOUND;
		} catch (IllegalArgumentException | RestClientException ex) {
			return TurnstileStatus.OPEN_UNKNOWN;
		}
	}
}
