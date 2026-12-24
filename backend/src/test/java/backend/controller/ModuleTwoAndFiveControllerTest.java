package backend.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.dto.CompetitorAnalysisDto;
import backend.dto.CompetitorAnalysisDto.PriceSummary;
import backend.dto.CompetitorAnalysisDto.RatingSummary;
import backend.dto.LocationMapDto;
import backend.dto.LocationMapDto.AreaBoundaryDto;
import backend.dto.LocationRecommendationDto;
import backend.exception.InvalidRequestException;
import backend.service.CompetitorAnalysisService;
import backend.service.LocationRecommendationService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({CompetitorController.class, LocationController.class})
class ModuleTwoAndFiveControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CompetitorAnalysisService competitorAnalysisService;

	@MockitoBean
	private LocationRecommendationService locationRecommendationService;

	@Test
	void getCompetitorsReturnsStructuredAnalysis() throws Exception {
		CompetitorAnalysisDto dto = new CompetitorAnalysisDto(
				17.81, 83.35, 2, 5, 9, "MODERATE", "5 mapped competitors within 1 km.",
				new RatingSummary(4.1, 3.5, 4.6, 4),
				new PriceSummary(150.0, 100.0, 200.0, 2, List.of("100 for one"), "free text"),
				Map.of("Biryani", 2L),
				List.of(),
				4,
				1
		);
		when(competitorAnalysisService.analyzeCompetitors(17.81, 83.35, null))
				.thenReturn(new CompetitorAnalysisService.CompetitorAnalysisResult(dto, Map.of("coordinateSource", "public.restaurant_coordinates")));

		mockMvc.perform(get("/api/competitors").param("latitude", "17.81").param("longitude", "83.35"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.countWithin500m").value(2))
				.andExpect(jsonPath("$.data.countWithin1km").value(5))
				.andExpect(jsonPath("$.data.countWithin2km").value(9))
				.andExpect(jsonPath("$.data.densityLevel").value("MODERATE"));
	}

	@Test
	void getCompetitorsMissingParamReturnsBadRequest() throws Exception {
		mockMvc.perform(get("/api/competitors").param("latitude", "17.81"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Missing required query parameter: longitude"));
	}

	@Test
	void recommendLocationsReturnsRankedCandidates() throws Exception {
		LocationRecommendationDto item = new LocationRecommendationDto(
				1, 42L, "Kommadi", 17.83, 83.35,
				1, 2, 4, 2, 3, 5, 1, 2, 3, 0, 1, 1,
				12.5, 92.4, Map.of("schools500m", 3.0),
				"PRELIMINARY_HEURISTIC", "Preliminary heuristic disclaimer."
		);
		when(locationRecommendationService.recommendTopLocations("Kommadi", null))
				.thenReturn(new LocationRecommendationService.LocationQueryResult(
						List.of(item),
						Map.of("area", "Kommadi", "scoreType", "PRELIMINARY_HEURISTIC")
				));

		mockMvc.perform(get("/api/locations/recommend").param("area", "Kommadi"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].rank").value(1))
				.andExpect(jsonPath("$.data[0].candidateId").value(42))
				.andExpect(jsonPath("$.data[0].scoreType").value("PRELIMINARY_HEURISTIC"));
	}

	@Test
	void recommendLocationsRejectsInvalidArea() throws Exception {
		when(locationRecommendationService.recommendTopLocations("Invalid", null))
				.thenThrow(new InvalidRequestException("Unknown area 'Invalid'. Supported areas: Kommadi, Madhurawada"));

		mockMvc.perform(get("/api/locations/recommend").param("area", "Invalid"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void getMapLocationsReturnsCandidatesAndBoundaries() throws Exception {
		LocationMapDto mapDto = new LocationMapDto(
				List.of(),
				List.of(new AreaBoundaryDto(1L, "Kommadi", "{\"type\":\"MultiPolygon\",\"coordinates\":[]}")),
				"PRELIMINARY_HEURISTIC",
				"Preliminary heuristic disclaimer."
		);
		when(locationRecommendationService.getMapData(null))
				.thenReturn(new LocationRecommendationService.LocationMapResult(mapDto, Map.of("candidateCount", 0)));

		mockMvc.perform(get("/api/locations/map"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.areaBoundaries[0].areaName").value("Kommadi"))
				.andExpect(jsonPath("$.data.scoreType").value("PRELIMINARY_HEURISTIC"));
	}
}
