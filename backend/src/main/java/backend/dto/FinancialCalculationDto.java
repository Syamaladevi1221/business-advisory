package backend.dto;

import java.math.BigDecimal;
import java.util.Map;

public record FinancialCalculationDto(
		String businessType,
		BigDecimal initialInvestment,
		BigDecimal monthlyFixedExpenses,
		BigDecimal monthlyVariableExpenses,
		BigDecimal totalMonthlyExpenses,
		BigDecimal estimatedMonthlyRevenue,
		BigDecimal estimatedMonthlyProfit,
		BigDecimal estimatedAnnualProfit,
		BigDecimal contributionMarginPerCustomer,
		String breakEvenStatus,
		Integer breakEvenMonthlyCustomers,
		BigDecimal breakEvenDailyCustomers,
		BigDecimal breakEvenMonthlyRevenue,
		BigDecimal paybackMonths,
		BigDecimal monthlyRoiPercent,
		BigDecimal annualRoiPercent,
		boolean profitable,
		Map<String, Object> userProvidedValues,
		Map<String, Object> assumedValues,
		Map<String, String> formulasUsed
) {
}
