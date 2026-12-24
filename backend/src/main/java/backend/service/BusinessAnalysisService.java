package backend.service;

import backend.ai.RecommendationGenerator;
import backend.ai.RecommendationGenerator.RecommendationContext;
import backend.dto.BusinessAnalysisDto;
import backend.dto.BusinessAnalysisDto.RecommendationDto;
import backend.dto.BusinessAnalysisRequest;
import backend.dto.CompetitorAnalysisDto;
import backend.dto.FinancialCalculationDto;
import backend.dto.LocationRecommendationDto;
import backend.dto.MarketGapDto;
import backend.dto.MarketGapRequest;
import backend.dto.ReviewAnalysisDto;
import backend.dto.RiskAssessmentDto;
import backend.exception.InvalidRequestException;
import backend.service.BusinessRiskAssessmentService.RiskInputs;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BusinessAnalysisService {

	private static final int DEFAULT_TOP_LOCATIONS_LIMIT = 5;

	private final CompetitorAnalysisService competitorAnalysisService;
	private final ReviewAnalysisService reviewAnalysisService;
	private final MarketGapDiscoveryService marketGapDiscoveryService;
	private final LocationRecommendationService locationRecommendationService;
	private final FinancialFeasibilityService financialFeasibilityService;
	private final BusinessRiskAssessmentService riskAssessmentService;
	private final RecommendationGenerator recommendationGenerator;

	public BusinessAnalysisService(
			CompetitorAnalysisService competitorAnalysisService,
			ReviewAnalysisService reviewAnalysisService,
			MarketGapDiscoveryService marketGapDiscoveryService,
			LocationRecommendationService locationRecommendationService,
			FinancialFeasibilityService financialFeasibilityService,
			BusinessRiskAssessmentService riskAssessmentService,
			RecommendationGenerator recommendationGenerator
	) {
		this.competitorAnalysisService = competitorAnalysisService;
		this.reviewAnalysisService = reviewAnalysisService;
		this.marketGapDiscoveryService = marketGapDiscoveryService;
		this.locationRecommendationService = locationRecommendationService;
		this.financialFeasibilityService = financialFeasibilityService;
		this.riskAssessmentService = riskAssessmentService;
		this.recommendationGenerator = recommendationGenerator;
	}

	public BusinessAnalysisDto analyzeBusiness(BusinessAnalysisRequest request) {
		if (request == null) {
			throw new InvalidRequestException("Business analysis request body is required.");
		}
		boolean hasLat = request.latitude() != null;
		boolean hasLon = request.longitude() != null;
		if (hasLat != hasLon) {
			throw new InvalidRequestException("Both latitude and longitude must be provided together.");
		}

		String businessType = resolveBusinessType(request);
		String area = AreaValidationService.normalizeBlank(request.area());
		int topLimit = request.topLocationsLimit() == null ? DEFAULT_TOP_LOCATIONS_LIMIT : request.topLocationsLimit();

		List<LocationRecommendationDto> topLocations = List.of();
		String resolvedArea = null;
		if (area != null) {
			var locationResult = locationRecommendationService.recommendTopLocations(area, topLimit);
			topLocations = locationResult.items();
			resolvedArea = String.valueOf(locationResult.meta().get("area"));
		}

		Double analyzedLat = request.latitude();
		Double analyzedLon = request.longitude();
		String coordinatesSource = "NONE";
		if (analyzedLat != null && analyzedLon != null) {
			coordinatesSource = "USER_PROVIDED";
		} else if (!topLocations.isEmpty()) {
			analyzedLat = topLocations.get(0).latitude();
			analyzedLon = topLocations.get(0).longitude();
			coordinatesSource = "TOP_RECOMMENDED_CANDIDATE_" + topLocations.get(0).candidateId();
		}

		CompetitorAnalysisDto competitorAnalysis = null;
		if (analyzedLat != null && analyzedLon != null) {
			competitorAnalysis = competitorAnalysisService
					.analyzeCompetitors(analyzedLat, analyzedLon, 2000.0)
					.analysis();
		}

		ReviewAnalysisDto reviewAnalysis = reviewAnalysisService.analyzeReviews(request.reviews());

		MarketGapDto marketGapAnalysis = marketGapDiscoveryService.discoverGaps(new MarketGapRequest(
				analyzedLat,
				analyzedLon,
				resolvedArea,
				businessType,
				request.reviews()
		));

		FinancialCalculationDto financials = request.financials() == null
				? null
				: financialFeasibilityService.calculate(request.financials());

		BigDecimal topScore = topLocations.isEmpty()
				? null
				: BigDecimal.valueOf(topLocations.get(0).suitabilityScore());
		Integer nearbyInstitutions1km = topLocations.isEmpty()
				? null
				: topLocations.get(0).schools1km() + topLocations.get(0).colleges1km() + topLocations.get(0).universities1km();

		RiskAssessmentDto riskAssessment = riskAssessmentService.assess(new RiskInputs(
				financials,
				competitorAnalysis == null ? null : competitorAnalysis.countWithin500m(),
				competitorAnalysis == null ? null : competitorAnalysis.countWithin1km(),
				topScore,
				nearbyInstitutions1km,
				reviewAnalysis.reviewDataAvailable(),
				reviewAnalysis.totalReviewsAnalyzed()
		));

		RecommendationDto recommendation = recommendationGenerator.generate(new RecommendationContext(
				businessType,
				resolvedArea,
				analyzedLat,
				analyzedLon,
				coordinatesSource,
				competitorAnalysis,
				reviewAnalysis,
				marketGapAnalysis,
				topLocations,
				financials,
				riskAssessment
		));

		return new BusinessAnalysisDto(
				businessType,
				resolvedArea,
				analyzedLat,
				analyzedLon,
				coordinatesSource,
				competitorAnalysis,
				reviewAnalysis,
				marketGapAnalysis,
				topLocations,
				financials,
				riskAssessment,
				recommendation
		);
	}

	private String resolveBusinessType(BusinessAnalysisRequest request) {
		String fromTop = AreaValidationService.normalizeBlank(request.businessType());
		if (fromTop != null) {
			return fromTop;
		}
		if (request.financials() != null) {
			String fromFin = AreaValidationService.normalizeBlank(request.financials().businessType());
			if (fromFin != null) {
				return fromFin;
			}
		}
		return "Food Business";
	}
}
