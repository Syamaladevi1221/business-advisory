package backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;

public record RiskAssessmentRequest(
		@Valid FinancialCalculationRequest financials,
		@Min(0) Integer competitorCount500m,
		@Min(0) Integer competitorCount1km,
		@Min(0) Integer competitorCount2km,
		BigDecimal suitabilityScore,
		@Min(0) Integer nearbyInstitutions1km,
		Boolean reviewDataAvailable,
		Integer reviewCount
) {
}
