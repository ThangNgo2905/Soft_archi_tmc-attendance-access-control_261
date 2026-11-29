package com.tmc.aac.infrastructure.adapter;

import com.tmc.aac.gate.domain.TurnstileStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpTurnstileAdapterTest {

	private MockRestServiceServer server;
	private HttpTurnstileAdapter adapter;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder().baseUrl("http://turnstile.local");
		server = MockRestServiceServer.bindTo(builder).build();
		adapter = new HttpTurnstileAdapter(builder.build());
	}

	@Test
	void unlockReturnsTrueAndFalseBasedOnControllerResponse() {
		server.expect(requestTo("http://turnstile.local/api/turnstile/unlock"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(jsonPath("$.gateId").value("GATE_BD_IN_01"))
				.andExpect(jsonPath("$.transactionId").value("tx-1"))
				.andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

		server.expect(requestTo("http://turnstile.local/api/turnstile/unlock"))
				.andExpect(method(HttpMethod.POST))
				.andRespond(withSuccess("{\"success\":false}", MediaType.APPLICATION_JSON));

		assertTrue(adapter.unlock("GATE_BD_IN_01", "tx-1"));
		assertFalse(adapter.unlock("GATE_BD_IN_01", "tx-2"));
		server.verify();
	}

	@Test
	void queryStatusMapsConfirmedNotFoundServerErrorAndUnknownOutcome() {
		server.expect(requestTo("http://turnstile.local/api/v1/commands/tx-ok"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"outcome\":\"OPEN_CONFIRMED\"}", MediaType.APPLICATION_JSON));

		server.expect(requestTo("http://turnstile.local/api/v1/commands/tx-missing"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withStatus(HttpStatus.NOT_FOUND));

		server.expect(requestTo("http://turnstile.local/api/v1/commands/tx-err"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

		server.expect(requestTo("http://turnstile.local/api/v1/commands/tx-weird"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"outcome\":\"UNRECOGNIZED\"}", MediaType.APPLICATION_JSON));

		assertEquals(TurnstileStatus.OPEN_CONFIRMED, adapter.queryStatus("tx-ok"));
		assertEquals(TurnstileStatus.NOT_FOUND, adapter.queryStatus("tx-missing"));
		assertEquals(TurnstileStatus.OPEN_UNKNOWN, adapter.queryStatus("tx-err"));
		assertEquals(TurnstileStatus.OPEN_UNKNOWN, adapter.queryStatus("tx-weird"));
		server.verify();
	}
}
