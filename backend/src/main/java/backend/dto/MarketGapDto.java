package backend.dto;

import java.util.List;
import java.util.Map;

public record MarketGapDto(
		String status,
		String disclaimer,
		boolean reviewDataAvailable,
		boolean spatialCompetitorDataUsed,
		Map<String, Long> nearbyFoodTypes,
		List<String> underrepresentedDatasetCategories,
		List<PotentialOpportunity> potentialOpportunities,
		ReviewAnalysisDto reviewInsights
) {

	public record PotentialOpportunity(
			String title,
			String category,
			String classification,
			String evidenceBasis,
			String rationale,
			String validationStep
	) {
	}
}
