package backend.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record CompetitorAnalysisDto(
		double queryLatitude,
		double queryLongitude,
		int countWithin500m,
		int countWithin1km,
		int countWithin2km,
		String densityLevel,
		String densityExplanation,
		RatingSummary ratingSummary,
		PriceSummary priceSummary,
		Map<String, Long> foodTypeDistribution,
		List<NearbyCompetitorDto> nearbyCompetitors,
		int matchedWithRestaurantDetailsCount,
		int unmatchedCoordinateOnlyCount
) {

	public record NearbyCompetitorDto(
			String name,
			String address,
			double latitude,
			double longitude,
			double distanceMeters,
			boolean attributeMatched,
			Long businessId,
			BigDecimal rating,
			String foodType,
			String averagePrice,
			String budget,
			String vegetarian
	) {
	}

	public record RatingSummary(
			Double averageRating,
			Double minRating,
			Double maxRating,
			int ratedCompetitorCount
	) {
	}

	public record PriceSummary(
			Double averageParsedPrice,
			Double minParsedPrice,
			Double maxParsedPrice,
			int parsedPriceCount,
			List<String> rawPriceSamples,
			String note
	) {
	}
}
