package backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BusinessAnalysisRequest(
		String businessType,
		String area,
		Double latitude,
		Double longitude,
		@Valid FinancialCalculationRequest financials,
		@Size(max = 500, message = "A maximum of 500 reviews can be analyzed per request.")
		List<String> reviews,
		@Min(value = 1, message = "topLocationsLimit must be between 1 and 20")
		@Max(value = 20, message = "topLocationsLimit must be between 1 and 20")
		Integer topLocationsLimit
) {
}
