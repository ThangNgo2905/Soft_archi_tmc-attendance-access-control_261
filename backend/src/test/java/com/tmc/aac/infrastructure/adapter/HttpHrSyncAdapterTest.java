package com.tmc.aac.infrastructure.adapter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpHrSyncAdapterTest {

	private MockRestServiceServer server;
	private HttpHrSyncAdapter adapter;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder().baseUrl("http://hr.local");
		server = MockRestServiceServer.bindTo(builder).build();
		adapter = new HttpHrSyncAdapter(builder.build());
	}

	@Test
	void syncAttendancePostsRecordsAndReturnsCount() {
		server.expect(requestTo("http://hr.local/api/hr/sync"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(jsonPath("$.records[0].employeeCode").value("EMP001"))
				.andRespond(withSuccess("{\"success\":true,\"count\":1}", MediaType.APPLICATION_JSON));

		int synced = adapter.syncAttendance(List.of(Map.of("employeeCode", "EMP001", "days", 22)));
		assertEquals(1, synced);
		server.verify();
	}
}
