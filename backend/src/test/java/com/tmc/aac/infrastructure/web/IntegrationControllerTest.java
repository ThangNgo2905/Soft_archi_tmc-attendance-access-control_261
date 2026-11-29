package com.tmc.aac.infrastructure.web;

import com.tmc.aac.gate.application.GateService;
import com.tmc.aac.gate.domain.TurnstileStatus;
import com.tmc.aac.hrsync.application.HrSyncService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class IntegrationControllerTest {

	private GateService gateService;
	private HrSyncService hrSyncService;
	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		gateService = mock(GateService.class);
		hrSyncService = mock(HrSyncService.class);
		mockMvc = MockMvcBuilders
				.standaloneSetup(new IntegrationController(gateService, hrSyncService))
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void turnstileUnlockReturns200AndRejectsBlankFieldsWith400() throws Exception {
		when(gateService.unlockGate("GATE_BD_IN_01", "tx-1")).thenReturn(true);

		mockMvc.perform(post("/api/v1/integration/turnstile/unlock")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"gateId\":\"GATE_BD_IN_01\",\"transactionId\":\"tx-1\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.unlocked").value(true));

		mockMvc.perform(post("/api/v1/integration/turnstile/unlock")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void turnstileStatusReturnsPortOutcome() throws Exception {
		when(gateService.queryTurnstileStatus("tx-123")).thenReturn(TurnstileStatus.OPEN_CONFIRMED);

		mockMvc.perform(get("/api/v1/integration/turnstile/status/tx-123"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.transactionId").value("tx-123"))
				.andExpect(jsonPath("$.data.status").value("OPEN_CONFIRMED"));
	}

	@Test
	void hrSyncReturnsCountAndRejectsNullRecordsWith400() throws Exception {
		when(hrSyncService.pushAttendanceToHr(anyList())).thenReturn(2);

		mockMvc.perform(post("/api/v1/integration/hr/sync")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"records\":[{\"emp\":\"EMP001\"},{\"emp\":\"EMP002\"}]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.count").value(2));

		mockMvc.perform(post("/api/v1/integration/hr/sync")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}
}
