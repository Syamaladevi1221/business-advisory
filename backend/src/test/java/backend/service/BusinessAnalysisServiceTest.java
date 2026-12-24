package backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import backend.ai.ConfigurableRecommendationGenerator;
import backend.ai.ConfigurableSentimentAnalyzer;
import backend.config.AiProperties;
import backend.config.NlpProperties;
import backend.dto.BusinessAnalysisRequest;
import backend.dto.CompetitorAnalysisDto;
import backend.dto.CompetitorAnalysisDto.PriceSummary;
import backend.dto.CompetitorAnalysisDto.RatingSummary;
import backend.dto.FinancialCalculationRequest;
import backend.dto.LocationRecommendationDto;
import backend.dto.MarketGapDto;
import backend.exception.InvalidRequestException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BusinessAnalysisServiceTest {

	@Mock
	private CompetitorAnalysisService competitorAnalysisService;

	@Mock
	private LocationRecommendationService locationRecommendationService;

	@Mock
	private MarketGapDiscoveryService marketGapDiscoveryService;

	private BusinessAnalysisService service;

	@BeforeEach
	void setUp() {
		ReviewAnalysisService reviewService =
				new ReviewAnalysisService(new ConfigurableSentimentAnalyzer(new NlpProperties()));
		FinancialFeasibilityService financeService = new FinancialFeasibilityService();
		BusinessRiskAssessmentService riskService = new BusinessRiskAssessmentService();
		ConfigurableRecommendationGenerator generator = new ConfigurableRecommendationGenerator(new AiProperties());

		service = new BusinessAnalysisService(
				competitorAnalysisService,
				reviewService,
				marketGapDiscoveryService,
				locationRecommendationService,
				financeService,
				riskService,
				generator
		);
	}

	@Test
	void orchestratesAllModulesAndUsesGroundedFallbackWhenNoLlmConfigured() {
		LocationRecommendationDto topCandidate = new LocationRecommendationDto(
				1, 101L, "Kommadi", 17.83, 83.35,
				1, 2, 4, 2, 3, 5, 1, 2, 3, 0, 1, 1,
				15.0, 88.5, Map.of("schools500m", 3.0),
				"PRELIMINARY_HEURISTIC", "Preliminary disclaimer"
		);
		when(locationRecommendationService.recommendTopLocations("Kommadi", 5))
				.thenReturn(new LocationRecommendationService.LocationQueryResult(
						List.of(topCandidate),
						Map.of("area", "Kommadi")
				));

		CompetitorAnalysisDto comp = new CompetitorAnalysisDto(
				17.83, 83.35, 1, 2, 4, "LOW", "Low density",
				new RatingSummary(4.2, 3.8, 4.5, 2),
				new PriceSummary(150.0, 100.0, 200.0, 2, List.of("100 for one"), "note"),
				Map.of("Biryani", 2L),
				List.of(), 2, 0
		);
		when(competitorAnalysisService.analyzeCompetitors(17.83, 83.35, 2000.0))
				.thenReturn(new CompetitorAnalysisService.CompetitorAnalysisResult(comp, Map.of()));

		when(marketGapDiscoveryService.discoverGaps(any())).thenReturn(new MarketGapDto(
				"COMPETITOR_DATA_ONLY_NO_REVIEWS",
				MarketGapDiscoveryService.DISCLAIMER,
				false, true, Map.of("Biryani", 2L), List.of("Cafe"), List.of(), null
		));

		BusinessAnalysisRequest request = new BusinessAnalysisRequest(
				"Cafe",
				"Kommadi",
				null,
				null,
				new FinancialCalculationRequest(
						"Cafe", new BigDecimal("500000"), new BigDecimal("150"), 40,
						new BigDecimal("30000"), new BigDecimal("40000"), new BigDecimal("20000"), null, null
				),
				List.of(),
				null
		);

		var result = service.analyzeBusiness(request);

		assertThat(result.coordinatesSource()).isEqualTo("TOP_RECOMMENDED_CANDIDATE_101");
		assertThat(result.competitorAnalysis().countWithin1km()).isEqualTo(2);
		assertThat(result.topRecommendedLocations()).hasSize(1);
		assertThat(result.financialFeasibility().estimatedMonthlyProfit()).isEqualByComparingTo("90000.00");
		assertThat(result.riskAssessment().risks()).hasSize(5);
		assertThat(result.recommendation().llmUsed()).isFalse();
		assertThat(result.recommendation().generationMode()).isEqualTo("STRUCTURED_RULE_BASED_NO_LLM");
		assertThat(result.recommendation().summary()).contains("88.5/100").contains("90000.00");
		assertThat(result.recommendation().uncertaintiesAndLimitations()).isNotEmpty();
	}

	@Test
	void rejectsPartialCoordinates() {
		BusinessAnalysisRequest request = new BusinessAnalysisRequest(
				"Cafe", "Kommadi", 17.83, null, null, null, null
		);
		assertThatThrownBy(() -> service.analyzeBusiness(request))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("latitude and longitude");
	}
}
