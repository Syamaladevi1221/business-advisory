package backend.dto;

import java.math.BigDecimal;

public record RestaurantDto(
		Long businessId,
		String businessName,
		String city,
		String foodType,
		BigDecimal rating,
		String budget,
		String address,
		String address2,
		String vegetarian,
		String source,
		String averagePrice,
		String averageDeliveryTime,
		String safetyMeasures,
		String locations,
		Double latitude,
		Double longitude,
		boolean hasCoordinates
) {
}
