package backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import backend.ai.ConfigurableSentimentAnalyzer;
import backend.config.NlpProperties;
import backend.dto.CompetitorAnalysisDto;
import backend.dto.CompetitorAnalysisDto.PriceSummary;
import backend.dto.CompetitorAnalysisDto.RatingSummary;
import backend.dto.MarketGapRequest;
import backend.entity.Restaurant;
import backend.exception.InvalidRequestException;
import backend.repository.RestaurantRepository;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MarketGapDiscoveryServiceTest {

	@Mock
	private RestaurantRepository restaurantRepository;

	@Mock
	private CompetitorAnalysisService competitorAnalysisService;

	private MarketGapDiscoveryService service;

	@BeforeEach
	void setUp() {
		ReviewAnalysisService reviewService =
				new ReviewAnalysisService(new ConfigurableSentimentAnalyzer(new NlpProperties()));
		service = new MarketGapDiscoveryService(restaurantRepository, competitorAnalysisService, reviewService);
	}

	@Test
	void combinesDatasetComparisonAndReviewSignalsAsPotentialOpportunities() {
		when(restaurantRepository.findAll()).thenReturn(List.of(
				restaurant(1L, "South Indian"),
				restaurant(2L, "South Indian"),
				restaurant(3L, "South Indian"),
				restaurant(4L, "South Indian"),
				restaurant(5L, "South Indian"),
				restaurant(6L, "Biryani")
		));
		CompetitorAnalysisDto comp = new CompetitorAnalysisDto(
				17.81, 83.35, 1, 2, 3, "LOW", "Low",
				new RatingSummary(4.0, 4.0, 4.0, 1),
				new PriceSummary(150.0, 150.0, 150.0, 1, List.of("150 for one"), "note"),
				Map.of("Biryani", 2L),
				List.of(), 1, 1
		);
		when(competitorAnalysisService.analyzeCompetitors(17.81, 83.35, 2000.0))
				.thenReturn(new CompetitorAnalysisService.CompetitorAnalysisResult(comp, Map.of()));

		var result = service.discoverGaps(new MarketGapRequest(
				17.81, 83.35, "Madhurawada", "Cafe",
				List.of("Delivery was very late and cold")
		));

		assertThat(result.status()).isEqualTo("COMBINED_ANALYSIS");
		assertThat(result.underrepresentedDatasetCategories()).containsExactly("South Indian");
		assertThat(result.potentialOpportunities())
				.allMatch(o -> "POTENTIAL_OPPORTUNITY".equals(o.classification()));
	}

	@Test
	void rejectsPartialCoordinates() {
		assertThatThrownBy(() -> service.discoverGaps(new MarketGapRequest(17.81, null, null, null, List.of())))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("latitude and longitude");
	}

	private Restaurant restaurant(Long id, String foodType) {
		return new Restaurant(id, "R" + id, "Visakhapatnam", foodType, null, null, null,
				null, null, null, null, null, null, null, null, null);
	}
}
