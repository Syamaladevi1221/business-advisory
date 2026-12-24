package backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.dto.BusinessAnalysisDto;
import backend.dto.BusinessAnalysisDto.RecommendationDto;
import backend.service.BusinessAnalysisService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BusinessAnalysisController.class)
class ModuleEightControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private BusinessAnalysisService businessAnalysisService;

	@Test
	void analyzeBusinessReturnsCompleteEnvelope() throws Exception {
		RecommendationDto rec = new RecommendationDto(
				"Grounded analysis summary.",
				List.of("Finding 1"),
				List.of("Step 1"),
				List.of("Limitation 1"),
				"STRUCTURED_RULE_BASED_NO_LLM",
				"grounded-rule-summary",
				false
		);
		BusinessAnalysisDto dto = new BusinessAnalysisDto(
				"Cafe", "Kommadi", 17.83, 83.35, "TOP_RECOMMENDED_CANDIDATE_101",
				null, null, null, List.of(), null, null, rec
		);
		when(businessAnalysisService.analyzeBusiness(any())).thenReturn(dto);

		mockMvc.perform(post("/api/business/analyze")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"businessType\":\"Cafe\",\"area\":\"Kommadi\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.recommendation.generationMode").value("STRUCTURED_RULE_BASED_NO_LLM"))
				.andExpect(jsonPath("$.meta.llmUsed").value(false))
				.andExpect(jsonPath("$.meta.coordinatesSource").value("TOP_RECOMMENDED_CANDIDATE_101"));
	}

	@Test
	void analyzeBusinessValidatesNestedTopLocationsLimit() throws Exception {
		mockMvc.perform(post("/api/business/analyze")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"area\":\"Kommadi\",\"topLocationsLimit\":50}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.meta.errors.topLocationsLimit").exists());
	}
}
