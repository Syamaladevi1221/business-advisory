package backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.entity.Restaurant;
import backend.exception.InvalidRequestException;
import backend.repository.AreaBoundaryRepository;
import backend.repository.RestaurantRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

	@Mock
	private RestaurantRepository restaurantRepository;

	@Mock
	private AreaBoundaryRepository areaBoundaryRepository;

	private RestaurantService restaurantService;

	@BeforeEach
	void setUp() {
		AreaValidationService areaValidationService = new AreaValidationService(areaBoundaryRepository);
		restaurantService = new RestaurantService(restaurantRepository, areaValidationService);
	}

	@Test
	void getRestaurantsWithoutFiltersReturnsMetadataCounts() {
		Restaurant withCoords = new Restaurant(
				1L, "Coastal Spice", "Visakhapatnam", "South Indian",
				new BigDecimal("4.3"), "Budget", "Madhurawada Main Road", "No", "dataset",
				"Madhurawada", "150 for one", "30 mins", "Verified", "Madhurawada",
				17.8123, 83.3567
		);
		Restaurant withoutCoords = new Restaurant(
				2L, "Tea Hub", "Visakhapatnam", "Beverages",
				null, "Budget", "Kommadi Junction", "Yes", "dataset",
				null, null, null, null, "Kommadi",
				null, null
		);
		when(restaurantRepository.findFiltered(null, null, null)).thenReturn(List.of(withCoords, withoutCoords));

		RestaurantService.RestaurantQueryResult result = restaurantService.getRestaurants(null, null, null);

		assertThat(result.items()).hasSize(2);
		assertThat(result.items().get(0).hasCoordinates()).isTrue();
		assertThat(result.items().get(1).hasCoordinates()).isFalse();
		assertThat(result.meta())
				.containsEntry("total", 2)
				.containsEntry("withCoordinates", 1L)
				.containsEntry("withoutCoordinates", 1L)
				.containsEntry("withRating", 1L)
				.containsKey("dataNote");
	}

	@Test
	void getRestaurantsWithAreaNormalizesParameters() {
		when(areaBoundaryRepository.findCanonicalAreaName("madhurawada")).thenReturn(Optional.of("Madhurawada"));
		when(restaurantRepository.findFiltered("Madhurawada", "Biryani", "spice")).thenReturn(List.of());

		RestaurantService.RestaurantQueryResult result =
				restaurantService.getRestaurants(" madhurawada ", " Biryani ", " spice ");

		assertThat(result.items()).isEmpty();
		assertThat(result.meta())
				.containsEntry("total", 0)
				.containsEntry("area", "Madhurawada")
				.containsEntry("foodType", "Biryani")
				.containsEntry("search", "spice");
		verify(restaurantRepository).findFiltered("Madhurawada", "Biryani", "spice");
	}

	@Test
	void getRestaurantsWithUnknownAreaThrowsInvalidRequest() {
		when(areaBoundaryRepository.findCanonicalAreaName("UnknownArea")).thenReturn(Optional.empty());
		when(areaBoundaryRepository.findAllAreaNames()).thenReturn(List.of("Kommadi", "Madhurawada"));

		assertThatThrownBy(() -> restaurantService.getRestaurants("UnknownArea", null, null))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("Kommadi, Madhurawada");
	}
}
