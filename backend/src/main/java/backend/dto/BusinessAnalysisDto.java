package backend.dto;

import java.util.List;

public record BusinessAnalysisDto(
		String businessType,
		String targetArea,
		Double analyzedLatitude,
		Double analyzedLongitude,
		String coordinatesSource,
		CompetitorAnalysisDto competitorAnalysis,
		ReviewAnalysisDto reviewAnalysis,
		MarketGapDto marketGapAnalysis,
		List<LocationRecommendationDto> topRecommendedLocations,
		FinancialCalculationDto financialFeasibility,
		RiskAssessmentDto riskAssessment,
		RecommendationDto recommendation
) {

	public record RecommendationDto(
			String summary,
			List<String> keyFindings,
			List<String> actionableNextSteps,
			List<String> uncertaintiesAndLimitations,
			String generationMode,
			String providerOrModel,
			boolean llmUsed
	) {
	}
}
