package backend.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.service.BusinessRiskAssessmentService;
import backend.service.FinancialFeasibilityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({FinanceController.class, RiskController.class})
@Import({FinancialFeasibilityService.class, BusinessRiskAssessmentService.class})
class ModuleSixAndSevenControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void calculateFinanceReturnsDetailedBreakdown() throws Exception {
		String body = """
				{
				  "businessType": "Cafe",
				  "initialInvestment": 500000,
				  "expectedSellingPrice": 150,
				  "estimatedDailyCustomers": 40,
				  "monthlyRent": 30000,
				  "employeeExpenses": 40000,
				  "otherOperatingExpenses": 20000
				}
				""";

		mockMvc.perform(post("/api/finance/calculate")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.estimatedMonthlyRevenue").value(180000.0))
				.andExpect(jsonPath("$.data.estimatedMonthlyProfit").value(90000.0))
				.andExpect(jsonPath("$.data.breakEvenMonthlyCustomers").value(600))
				.andExpect(jsonPath("$.data.assumedValues.operatingDaysPerMonth").value(30))
				.andExpect(jsonPath("$.meta.hasAssumptions").value(true));
	}

	@Test
	void calculateFinanceRejectsNegativeAndMissingInputs() throws Exception {
		String body = """
				{
				  "businessType": "",
				  "initialInvestment": -100,
				  "expectedSellingPrice": 0,
				  "estimatedDailyCustomers": 0,
				  "monthlyRent": -1,
				  "employeeExpenses": 1000,
				  "otherOperatingExpenses": 500
				}
				""";

		mockMvc.perform(post("/api/finance/calculate")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Request validation failed."))
				.andExpect(jsonPath("$.meta.errors.businessType").exists())
				.andExpect(jsonPath("$.meta.errors.initialInvestment").exists());
	}

	@Test
	void assessRiskReturnsFiveTransparentRiskCategories() throws Exception {
		String body = """
				{
				  "competitorCount500m": 4,
				  "competitorCount1km": 9,
				  "suitabilityScore": 65,
				  "nearbyInstitutions1km": 5,
				  "reviewDataAvailable": false
				}
				""";

		mockMvc.perform(post("/api/risk/assess")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.assessmentMethod").value("RULE_BASED_HEURISTIC"))
				.andExpect(jsonPath("$.data.risks.length()").value(5));
	}
}
