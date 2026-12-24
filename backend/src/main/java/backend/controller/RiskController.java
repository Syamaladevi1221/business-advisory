package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.FinancialCalculationDto;
import backend.dto.RiskAssessmentDto;
import backend.dto.RiskAssessmentRequest;
import backend.service.BusinessRiskAssessmentService;
import backend.service.BusinessRiskAssessmentService.RiskInputs;
import backend.service.FinancialFeasibilityService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/risk")
public class RiskController {

	private final BusinessRiskAssessmentService riskAssessmentService;
	private final FinancialFeasibilityService financialFeasibilityService;

	public RiskController(
			BusinessRiskAssessmentService riskAssessmentService,
			FinancialFeasibilityService financialFeasibilityService
	) {
		this.riskAssessmentService = riskAssessmentService;
		this.financialFeasibilityService = financialFeasibilityService;
	}

	@PostMapping("/assess")
	public ResponseEntity<ApiResponse<RiskAssessmentDto>> assess(@Valid @RequestBody RiskAssessmentRequest request) {
		FinancialCalculationDto financials = request.financials() == null
				? null
				: financialFeasibilityService.calculate(request.financials());

		RiskAssessmentDto result = riskAssessmentService.assess(new RiskInputs(
				financials,
				request.competitorCount500m(),
				request.competitorCount1km(),
				request.suitabilityScore(),
				request.nearbyInstitutions1km(),
				request.reviewDataAvailable(),
				request.reviewCount()
		));

		return ResponseEntity.ok(ApiResponse.ok(
				result,
				Map.of("assessmentMethod", BusinessRiskAssessmentService.ASSESSMENT_METHOD)
		));
	}
}
