package backend.dto;

import java.util.Map;

public record LocationRecommendationDto(
		int rank,
		Long candidateId,
		String areaName,
		double latitude,
		double longitude,
		int restaurants500m,
		int restaurants1km,
		int restaurants2km,
		int schools500m,
		int schools1km,
		int schools2km,
		int colleges500m,
		int colleges1km,
		int colleges2km,
		int universities500m,
		int universities1km,
		int universities2km,
		double rawWeightedScore,
		double suitabilityScore,
		Map<String, Double> scoreBreakdown,
		String scoreType,
		String scoreDisclaimer
) {
}
