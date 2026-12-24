package backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import backend.exception.InvalidRequestException;
import backend.repository.CompetitorRepository;
import backend.repository.CompetitorRepository.NearbyCompetitorRow;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CompetitorAnalysisServiceTest {

	@Mock
	private CompetitorRepository competitorRepository;

	private CompetitorAnalysisService service;

	@BeforeEach
	void setUp() {
		service = new CompetitorAnalysisService(competitorRepository);
	}

	@Test
	void analyzesCountsRatingsPricesAndDensityAcrossRadii() {
		when(competitorRepository.findNearbyCompetitors(17.81, 83.35, 2000.0)).thenReturn(List.of(
				new NearbyCompetitorRow("Spice House", "Road 1", 17.8105, 83.3505, 320.0,
						101L, new BigDecimal("4.4"), "Biryani, South Indian", "100 for one", "Budget", "No"),
				new NearbyCompetitorRow("Tea Point", "Road 2", 17.815, 83.355, 850.0,
						102L, new BigDecimal("3.8"), "Beverages", "200 for two", "Budget", "Yes"),
				new NearbyCompetitorRow("Unmatched Spot", "Road 3", 17.82, 83.36, 1650.0,
						null, null, null, null, null, null)
		));

		var result = service.analyzeCompetitors(17.81, 83.35, null);
		var dto = result.analysis();

		assertThat(dto.countWithin500m()).isEqualTo(1);
		assertThat(dto.countWithin1km()).isEqualTo(2);
		assertThat(dto.countWithin2km()).isEqualTo(3);
		assertThat(dto.densityLevel()).isEqualTo("LOW");
		assertThat(dto.matchedWithRestaurantDetailsCount()).isEqualTo(2);
		assertThat(dto.unmatchedCoordinateOnlyCount()).isEqualTo(1);
		assertThat(dto.ratingSummary().averageRating()).isEqualTo(4.1);
		assertThat(dto.ratingSummary().ratedCompetitorCount()).isEqualTo(2);
		assertThat(dto.priceSummary().averageParsedPrice()).isEqualTo(150.0);
		assertThat(dto.priceSummary().parsedPriceCount()).isEqualTo(2);
		assertThat(dto.foodTypeDistribution())
				.containsEntry("Biryani", 1L)
				.containsEntry("South Indian", 1L)
				.containsEntry("Beverages", 1L);
	}

	@Test
	void rejectsInvalidCoordinates() {
		assertThatThrownBy(() -> service.analyzeCompetitors(95.0, 83.35, null))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("latitude");
		assertThatThrownBy(() -> service.analyzeCompetitors(17.81, -200.0, null))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("longitude");
		assertThatThrownBy(() -> service.analyzeCompetitors(Double.NaN, 83.35, null))
				.isInstanceOf(InvalidRequestException.class);
	}

	@Test
	void rejectsInvalidRadius() {
		assertThatThrownBy(() -> service.analyzeCompetitors(17.81, 83.35, 50.0))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("radiusMeters");
	}
}
