package backend.service;

import backend.dto.FinancialCalculationDto;
import backend.dto.FinancialCalculationRequest;
import backend.exception.InvalidRequestException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class FinancialFeasibilityService {

	private static final int DEFAULT_OPERATING_DAYS = 30;
	private static final BigDecimal HUNDRED = new BigDecimal("100");
	private static final BigDecimal TWELVE = new BigDecimal("12");

	public FinancialCalculationDto calculate(FinancialCalculationRequest request) {
		if (request == null) {
			throw new InvalidRequestException("Financial calculation request body is required.");
		}

		boolean daysProvided = request.operatingDaysPerMonth() != null;
		int operatingDays = daysProvided ? request.operatingDaysPerMonth() : DEFAULT_OPERATING_DAYS;

		boolean variableCostProvided = request.variableCostPerCustomer() != null;
		BigDecimal variableCostPerCustomer = variableCostProvided
				? scale2(request.variableCostPerCustomer())
				: BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

		BigDecimal initialInvestment = scale2(request.initialInvestment());
		BigDecimal sellingPrice = scale2(request.expectedSellingPrice());
		BigDecimal dailyCustomers = BigDecimal.valueOf(request.estimatedDailyCustomers());
		BigDecimal days = BigDecimal.valueOf(operatingDays);

		BigDecimal monthlyRent = scale2(request.monthlyRent());
		BigDecimal employeeExpenses = scale2(request.employeeExpenses());
		BigDecimal otherOperatingExpenses = scale2(request.otherOperatingExpenses());

		BigDecimal monthlyFixedExpenses = scale2(monthlyRent.add(employeeExpenses).add(otherOperatingExpenses));
		BigDecimal monthlyCustomers = dailyCustomers.multiply(days);
		BigDecimal monthlyVariableExpenses = scale2(variableCostPerCustomer.multiply(monthlyCustomers));
		BigDecimal totalMonthlyExpenses = scale2(monthlyFixedExpenses.add(monthlyVariableExpenses));

		BigDecimal estimatedMonthlyRevenue = scale2(sellingPrice.multiply(monthlyCustomers));
		BigDecimal estimatedMonthlyProfit = scale2(estimatedMonthlyRevenue.subtract(totalMonthlyExpenses));
		BigDecimal estimatedAnnualProfit = scale2(estimatedMonthlyProfit.multiply(TWELVE));
		BigDecimal contributionMarginPerCustomer = scale2(sellingPrice.subtract(variableCostPerCustomer));

		String breakEvenStatus;
		Integer breakEvenMonthlyCustomers = null;
		BigDecimal breakEvenDailyCustomers = null;
		BigDecimal breakEvenMonthlyRevenue = null;

		if (monthlyFixedExpenses.compareTo(BigDecimal.ZERO) == 0) {
			breakEvenStatus = "ZERO_FIXED_COSTS";
			breakEvenMonthlyCustomers = 0;
			breakEvenDailyCustomers = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
			breakEvenMonthlyRevenue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
		} else if (contributionMarginPerCustomer.compareTo(BigDecimal.ZERO) <= 0) {
			breakEvenStatus = "UNPROFITABLE_MARGIN";
		} else {
			breakEvenStatus = "ACHIEVABLE";
			BigDecimal exactMonthlyBreakEven = monthlyFixedExpenses.divide(
					contributionMarginPerCustomer, 0, RoundingMode.CEILING
			);
			breakEvenMonthlyCustomers = exactMonthlyBreakEven.intValueExact();
			breakEvenDailyCustomers = monthlyFixedExpenses.divide(
					contributionMarginPerCustomer.multiply(days), 2, RoundingMode.HALF_UP
			);
			breakEvenMonthlyRevenue = scale2(exactMonthlyBreakEven.multiply(sellingPrice));
		}

		BigDecimal paybackMonths = null;
		if (estimatedMonthlyProfit.compareTo(BigDecimal.ZERO) > 0) {
			paybackMonths = initialInvestment.divide(estimatedMonthlyProfit, 2, RoundingMode.HALF_UP);
		}

		BigDecimal monthlyRoiPercent = estimatedMonthlyProfit
				.multiply(HUNDRED)
				.divide(initialInvestment, 2, RoundingMode.HALF_UP);
		BigDecimal annualRoiPercent = estimatedAnnualProfit
				.multiply(HUNDRED)
				.divide(initialInvestment, 2, RoundingMode.HALF_UP);

		Map<String, Object> userProvidedValues = new LinkedHashMap<>();
		userProvidedValues.put("businessType", request.businessType().trim());
		userProvidedValues.put("initialInvestment", initialInvestment);
		userProvidedValues.put("expectedSellingPrice", sellingPrice);
		userProvidedValues.put("estimatedDailyCustomers", request.estimatedDailyCustomers());
		userProvidedValues.put("monthlyRent", monthlyRent);
		userProvidedValues.put("employeeExpenses", employeeExpenses);
		userProvidedValues.put("otherOperatingExpenses", otherOperatingExpenses);
		if (daysProvided) {
			userProvidedValues.put("operatingDaysPerMonth", operatingDays);
		}
		if (variableCostProvided) {
			userProvidedValues.put("variableCostPerCustomer", variableCostPerCustomer);
		}

		Map<String, Object> assumedValues = new LinkedHashMap<>();
		if (!daysProvided) {
			assumedValues.put("operatingDaysPerMonth", DEFAULT_OPERATING_DAYS);
			assumedValues.put("operatingDaysNote", "Assumed 30 operating days per month because operatingDaysPerMonth was not provided.");
		}
		if (!variableCostProvided) {
			assumedValues.put("variableCostPerCustomer", BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
			assumedValues.put("variableCostNote", "No variable cost/COGS per customer was supplied, so 0.00 is assumed. Provide variableCostPerCustomer for a more realistic profit and break-even calculation.");
		}

		Map<String, String> formulasUsed = new LinkedHashMap<>();
		formulasUsed.put("monthlyFixedExpenses", "monthlyRent + employeeExpenses + otherOperatingExpenses");
		formulasUsed.put("monthlyVariableExpenses", "variableCostPerCustomer * estimatedDailyCustomers * operatingDaysPerMonth");
		formulasUsed.put("totalMonthlyExpenses", "monthlyFixedExpenses + monthlyVariableExpenses");
		formulasUsed.put("estimatedMonthlyRevenue", "expectedSellingPrice * estimatedDailyCustomers * operatingDaysPerMonth");
		formulasUsed.put("estimatedMonthlyProfit", "estimatedMonthlyRevenue - totalMonthlyExpenses");
		formulasUsed.put("contributionMarginPerCustomer", "expectedSellingPrice - variableCostPerCustomer");
		formulasUsed.put("breakEvenMonthlyCustomers", "ceil(monthlyFixedExpenses / contributionMarginPerCustomer) when margin > 0");
		formulasUsed.put("breakEvenDailyCustomers", "monthlyFixedExpenses / (contributionMarginPerCustomer * operatingDaysPerMonth)");
		formulasUsed.put("paybackMonths", "initialInvestment / estimatedMonthlyProfit when monthly profit > 0");
		formulasUsed.put("monthlyRoiPercent", "(estimatedMonthlyProfit / initialInvestment) * 100");
		formulasUsed.put("annualRoiPercent", "((estimatedMonthlyProfit * 12) / initialInvestment) * 100");

		return new FinancialCalculationDto(
				request.businessType().trim(),
				initialInvestment,
				monthlyFixedExpenses,
				monthlyVariableExpenses,
				totalMonthlyExpenses,
				estimatedMonthlyRevenue,
				estimatedMonthlyProfit,
				estimatedAnnualProfit,
				contributionMarginPerCustomer,
				breakEvenStatus,
				breakEvenMonthlyCustomers,
				breakEvenDailyCustomers,
				breakEvenMonthlyRevenue,
				paybackMonths,
				monthlyRoiPercent,
				annualRoiPercent,
				estimatedMonthlyProfit.compareTo(BigDecimal.ZERO) > 0,
				userProvidedValues,
				assumedValues,
				formulasUsed
		);
	}

	private static BigDecimal scale2(BigDecimal value) {
		return value.setScale(2, RoundingMode.HALF_UP);
	}
}
