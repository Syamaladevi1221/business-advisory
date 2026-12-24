package backend.service;

import backend.dto.RestaurantDto;
import backend.entity.Restaurant;
import backend.repository.RestaurantRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RestaurantService {

	private final RestaurantRepository restaurantRepository;
	private final AreaValidationService areaValidationService;

	public RestaurantService(
			RestaurantRepository restaurantRepository,
			AreaValidationService areaValidationService
	) {
		this.restaurantRepository = restaurantRepository;
		this.areaValidationService = areaValidationService;
	}

	public RestaurantQueryResult getRestaurants(String area, String foodType, String search) {
		String canonicalArea = areaValidationService.resolveOptionalArea(area);
		String normalizedFoodType = AreaValidationService.normalizeBlank(foodType);
		String normalizedSearch = AreaValidationService.normalizeBlank(search);

		List<RestaurantDto> items = restaurantRepository
				.findFiltered(canonicalArea, normalizedFoodType, normalizedSearch)
				.stream()
				.map(this::toDto)
				.toList();

		long withCoordinates = items.stream().filter(RestaurantDto::hasCoordinates).count();
		long withRating = items.stream().filter(item -> item.rating() != null).count();

		Map<String, Object> meta = new LinkedHashMap<>();
		meta.put("total", items.size());
		meta.put("withCoordinates", withCoordinates);
		meta.put("withoutCoordinates", items.size() - withCoordinates);
		meta.put("withRating", withRating);
		if (canonicalArea != null) {
			meta.put("area", canonicalArea);
			meta.put("areaFilterMethod", "text match on locations/address/address_2 or PostGIS ST_Covers when coordinates exist");
		}
		if (normalizedFoodType != null) {
			meta.put("foodType", normalizedFoodType);
		}
		if (normalizedSearch != null) {
			meta.put("search", normalizedSearch);
		}
		meta.put("dataNote", "Sourced from public.restaurants. Only rows with non-null latitude/longitude have coordinates in this table; spatial radius analysis uses public.restaurant_coordinates.");

		return new RestaurantQueryResult(items, meta);
	}

	private RestaurantDto toDto(Restaurant restaurant) {
		boolean hasCoords = restaurant.getLatitude() != null && restaurant.getLongitude() != null;
		return new RestaurantDto(
				restaurant.getBusinessId(),
				restaurant.getBusinessName(),
				restaurant.getCity(),
				restaurant.getFoodType(),
				restaurant.getRating(),
				restaurant.getBudget(),
				restaurant.getAddress(),
				restaurant.getAddress2(),
				restaurant.getVegetarian(),
				restaurant.getSource(),
				restaurant.getAveragePrice(),
				restaurant.getAverageDeliveryTime(),
				restaurant.getSafetyMeasures(),
				restaurant.getLocations(),
				restaurant.getLatitude(),
				restaurant.getLongitude(),
				hasCoords
		);
	}

	public record RestaurantQueryResult(List<RestaurantDto> items, Map<String, Object> meta) {
	}
}
