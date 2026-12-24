package backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.ai.ConfigurableSentimentAnalyzer;
import backend.config.NlpProperties;
import backend.dto.MarketGapDto;
import backend.service.MarketGapDiscoveryService;
import backend.service.ReviewAnalysisService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ReviewController.class, MarketGapController.class})
@Import({ReviewAnalysisService.class, ConfigurableSentimentAnalyzer.class, NlpProperties.class})
class ModuleThreeAndFourControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private MarketGapDiscoveryService marketGapDiscoveryService;

	@Test
	void analyzeReviewsHandlesEmptyInputHonestly() throws Exception {
		mockMvc.perform(post("/api/reviews/analyze")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"businessName\":\"Test Cafe\",\"reviews\":[]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.reviewDataAvailable").value(false))
				.andExpect(jsonPath("$.data.analysisMode").value("NO_REVIEWS_AVAILABLE"));
	}

	@Test
	void analyzeReviewsReturnsSentimentAndThemes() throws Exception {
		String body = """
				{
				  "businessName": "Test Cafe",
				  "reviews": [
				    "Great tasty food and affordable price",
				    "Delivery was late and cold"
				  ]
				}
				""";

		mockMvc.perform(post("/api/reviews/analyze")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.reviewDataAvailable").value(true))
				.andExpect(jsonPath("$.data.sentimentSummary.positiveCount").value(1))
				.andExpect(jsonPath("$.data.sentimentSummary.negativeCount").value(1));
	}

	@Test
	void analyzeMarketGapsReturnsPotentialOpportunities() throws Exception {
		MarketGapDto dto = new MarketGapDto(
				"LIMITED_DATA",
				MarketGapDiscoveryService.DISCLAIMER,
				false,
				false,
				Map.of(),
				List.of(),
				List.of(),
				null
		);
		when(marketGapDiscoveryService.discoverGaps(any())).thenReturn(dto);

		mockMvc.perform(post("/api/market-gaps/analyze")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.status").value("LIMITED_DATA"));
	}
}
