package backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.dto.FinancialCalculationRequest;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FinancialFeasibilityServiceTest {

	private final FinancialFeasibilityService service = new FinancialFeasibilityService();

	@Test
	void calculatesProfitBreakEvenAndRoiWithExplicitAssumptions() {
		FinancialCalculationRequest req = new FinancialCalculationRequest(
				"Cafe",
				new BigDecimal("500000"),
				new BigDecimal("150"),
				40,
				new BigDecimal("30000"),
				new BigDecimal("40000"),
				new BigDecimal("20000"),
				null,
				null
		);

		var result = service.calculate(req);

		assertThat(result.monthlyFixedExpenses()).isEqualByComparingTo("90000.00");
		assertThat(result.monthlyVariableExpenses()).isEqualByComparingTo("0.00");
		assertThat(result.estimatedMonthlyRevenue()).isEqualByComparingTo("180000.00");
		assertThat(result.estimatedMonthlyProfit()).isEqualByComparingTo("90000.00");
		assertThat(result.breakEvenStatus()).isEqualTo("ACHIEVABLE");
		assertThat(result.breakEvenMonthlyCustomers()).isEqualTo(600);
		assertThat(result.breakEvenDailyCustomers()).isEqualByComparingTo("20.00");
		assertThat(result.paybackMonths()).isEqualByComparingTo("5.56");
		assertThat(result.annualRoiPercent()).isEqualByComparingTo("216.00");
		assertThat(result.profitable()).isTrue();
		assertThat(result.userProvidedValues()).doesNotContainKeys("operatingDaysPerMonth", "variableCostPerCustomer");
		assertThat(result.assumedValues()).containsKeys("operatingDaysPerMonth", "variableCostPerCustomer");
	}

	@Test
	void handlesUnprofitableMarginWhenVariableCostExceedsPrice() {
		FinancialCalculationRequest req = new FinancialCalculationRequest(
				"Quick Service Restaurant",
				new BigDecimal("300000"),
				new BigDecimal("100"),
				50,
				new BigDecimal("25000"),
				new BigDecimal("20000"),
				new BigDecimal("10000"),
				26,
				new BigDecimal("110")
		);

		var result = service.calculate(req);

		assertThat(result.breakEvenStatus()).isEqualTo("UNPROFITABLE_MARGIN");
		assertThat(result.breakEvenMonthlyCustomers()).isNull();
		assertThat(result.paybackMonths()).isNull();
		assertThat(result.profitable()).isFalse();
		assertThat(result.assumedValues()).isEmpty();
	}
}
