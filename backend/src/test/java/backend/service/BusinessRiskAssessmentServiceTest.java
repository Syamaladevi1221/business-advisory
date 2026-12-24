package backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.dto.FinancialCalculationRequest;
import backend.service.BusinessRiskAssessmentService.RiskInputs;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class BusinessRiskAssessmentServiceTest {

	private final FinancialFeasibilityService financeService = new FinancialFeasibilityService();
	private final BusinessRiskAssessmentService riskService = new BusinessRiskAssessmentService();

	@Test
	void flagsHighRiskForDenseCompetitionLossAndMissingReviews() {
		var fin = financeService.calculate(new FinancialCalculationRequest(
				"Biryani Point", new BigDecimal("600000"), new BigDecimal("120"), 20,
				new BigDecimal("40000"), new BigDecimal("35000"), new BigDecimal("15000"), 30, new BigDecimal("60")
		));

		var assessment = riskService.assess(new RiskInputs(
				fin, 9, 18, new BigDecimal("35"), 1, false, 0
		));

		assertThat(assessment.assessmentMethod()).isEqualTo("RULE_BASED_HEURISTIC");
		assertThat(assessment.overallRiskLevel()).isEqualTo("HIGH");
		assertThat(assessment.risks()).hasSize(5);
		assertThat(assessment.risks())
				.filteredOn(r -> "COMPETITION".equals(r.category()))
				.first()
				.satisfies(r -> assertThat(r.level()).isEqualTo("HIGH"));
		assertThat(assessment.risks())
				.filteredOn(r -> "FINANCIAL".equals(r.category()))
				.first()
				.satisfies(r -> assertThat(r.level()).isEqualTo("HIGH"));
		assertThat(assessment.risks())
				.filteredOn(r -> "CUSTOMER_DEMAND_UNCERTAINTY".equals(r.category()))
				.first()
				.satisfies(r -> assertThat(r.level()).isEqualTo("HIGH"));
	}

	@Test
	void reportsInsufficientDataWhenInputsAreMissing() {
		var assessment = riskService.assess(new RiskInputs(null, null, null, null, null, false, 0));

		assertThat(assessment.insufficientDataCount()).isEqualTo(4);
		assertThat(assessment.risks())
				.filteredOn(r -> "LOCATION".equals(r.category()))
				.first()
				.satisfies(r -> assertThat(r.level()).isEqualTo("INSUFFICIENT_DATA"));
	}
}
