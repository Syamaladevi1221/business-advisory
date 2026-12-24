package backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record FinancialCalculationRequest(
		@NotBlank(message = "businessType is required")
		String businessType,

		@NotNull(message = "initialInvestment is required")
		@DecimalMin(value = "0.01", message = "initialInvestment must be greater than 0")
		BigDecimal initialInvestment,

		@NotNull(message = "expectedSellingPrice is required")
		@DecimalMin(value = "0.01", message = "expectedSellingPrice must be greater than 0")
		BigDecimal expectedSellingPrice,

		@NotNull(message = "estimatedDailyCustomers is required")
		@Min(value = 1, message = "estimatedDailyCustomers must be at least 1")
		Integer estimatedDailyCustomers,

		@NotNull(message = "monthlyRent is required")
		@DecimalMin(value = "0.00", message = "monthlyRent cannot be negative")
		BigDecimal monthlyRent,

		@NotNull(message = "employeeExpenses is required")
		@DecimalMin(value = "0.00", message = "employeeExpenses cannot be negative")
		BigDecimal employeeExpenses,

		@NotNull(message = "otherOperatingExpenses is required")
		@DecimalMin(value = "0.00", message = "otherOperatingExpenses cannot be negative")
		BigDecimal otherOperatingExpenses,

		@Min(value = 1, message = "operatingDaysPerMonth must be between 1 and 31")
		@Max(value = 31, message = "operatingDaysPerMonth must be between 1 and 31")
		Integer operatingDaysPerMonth,

		@DecimalMin(value = "0.00", message = "variableCostPerCustomer cannot be negative")
		BigDecimal variableCostPerCustomer
) {
}
