package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.FinancialCalculationDto;
import backend.dto.FinancialCalculationRequest;
import backend.service.FinancialFeasibilityService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/finance")
public class FinanceController {

	private final FinancialFeasibilityService financialFeasibilityService;

	public FinanceController(FinancialFeasibilityService financialFeasibilityService) {
		this.financialFeasibilityService = financialFeasibilityService;
	}

	@PostMapping("/calculate")
	public ResponseEntity<ApiResponse<FinancialCalculationDto>> calculate(@Valid @RequestBody FinancialCalculationRequest request) {
		FinancialCalculationDto result = financialFeasibilityService.calculate(request);
		return ResponseEntity.ok(ApiResponse.ok(
				result,
				Map.of(
						"hasAssumptions", !result.assumedValues().isEmpty(),
						"calculationNote", "All calculations use transparent mathematical formulas. No market prices or rent figures are invented."
				)
		));
	}
}
