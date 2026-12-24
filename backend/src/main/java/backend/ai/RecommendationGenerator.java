package backend.ai;

import backend.dto.BusinessAnalysisDto.RecommendationDto;
import backend.dto.CompetitorAnalysisDto;
import backend.dto.FinancialCalculationDto;
import backend.dto.LocationRecommendationDto;
import backend.dto.MarketGapDto;
import backend.dto.ReviewAnalysisDto;
import backend.dto.RiskAssessmentDto;
import java.util.List;

public interface RecommendationGenerator {

	RecommendationDto generate(RecommendationContext context);

	record RecommendationContext(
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
			RiskAssessmentDto riskAssessment
	) {
	}
}
