package backend.service;

import backend.dto.FinancialCalculationDto;
import backend.dto.RiskAssessmentDto;
import backend.dto.RiskAssessmentDto.RiskItemDto;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class BusinessRiskAssessmentService {

	public static final String ASSESSMENT_METHOD = "RULE_BASED_HEURISTIC";
	public static final String DISCLAIMER =
			"This risk assessment uses transparent rule-based thresholds and supplied analysis metrics, not a trained machine learning prediction model.";

	public RiskAssessmentDto assess(RiskInputs inputs) {
		RiskItemDto competition = assessCompetition(inputs.competitorCount500m(), inputs.competitorCount1km());
		RiskItemDto financial = assessFinancial(inputs.financials());
		RiskItemDto location = assessLocation(inputs.suitabilityScore(), inputs.nearbyInstitutions1km());
		RiskItemDto demand = assessDemandUncertainty(inputs.reviewDataAvailable(), inputs.reviewCount(), inputs.nearbyInstitutions1km());
		RiskItemDto operational = assessOperational(inputs.financials());

		List<RiskItemDto> risks = List.of(competition, financial, location, demand, operational);
		int insufficientCount = (int) risks.stream().filter(r -> "INSUFFICIENT_DATA".equals(r.level())).count();
		String overall = computeOverallRisk(risks);

		return new RiskAssessmentDto(overall, ASSESSMENT_METHOD, DISCLAIMER, insufficientCount, risks);
	}

	private RiskItemDto assessCompetition(Integer count500m, Integer count1km) {
		if (count1km == null && count500m == null) {
			return new RiskItemDto(
					"COMPETITION",
					"INSUFFICIENT_DATA",
					"No competitor count provided",
					"Nearby competitor counts were not supplied, so competition risk cannot be evaluated.",
					"Run GET /api/competitors with the target latitude and longitude first."
			);
		}
		int c1km = count1km == null ? 0 : count1km;
		int c500m = count500m == null ? 0 : count500m;
		if (c1km >= 15 || c500m >= 8) {
			return new RiskItemDto(
					"COMPETITION",
					"HIGH",
					"competitors_1km >= 15 OR competitors_500m >= 8",
					c500m + " competitor(s) within 500m and " + c1km + " within 1km indicates dense direct competition.",
					"Differentiate on niche cuisine, pricing, speed, or target an underserved nearby candidate location."
			);
		}
		if (c1km >= 6 || c500m >= 3) {
			return new RiskItemDto(
					"COMPETITION",
					"MEDIUM",
					"competitors_1km >= 6 OR competitors_500m >= 3",
					c500m + " competitor(s) within 500m and " + c1km + " within 1km indicates moderate competition.",
					"Compare competitor ratings, food types, and price points to establish a clear value proposition."
			);
		}
		return new RiskItemDto(
				"COMPETITION",
				"LOW",
				"competitors_1km < 6 AND competitors_500m < 3",
				c500m + " competitor(s) within 500m and " + c1km + " within 1km indicates relatively low mapped competition.",
				"Validate on the ground that low mapped counts are not due to missing map listings or low footfall."
		);
	}

	private RiskItemDto assessFinancial(FinancialCalculationDto fin) {
		if (fin == null) {
			return new RiskItemDto(
					"FINANCIAL",
					"INSUFFICIENT_DATA",
					"No financial calculation provided",
					"Financial feasibility outputs were not provided, so financial risk cannot be evaluated.",
					"Provide investment, pricing, customer estimate, and monthly expense inputs via POST /api/finance/calculate."
			);
		}
		if (!fin.profitable() || "UNPROFITABLE_MARGIN".equals(fin.breakEvenStatus())) {
			return new RiskItemDto(
					"FINANCIAL",
					"HIGH",
					"estimatedMonthlyProfit <= 0 OR breakEvenStatus == UNPROFITABLE_MARGIN",
					"Projected monthly profit is " + fin.estimatedMonthlyProfit() + " with break-even status " + fin.breakEvenStatus() + ".",
					"Lower fixed costs (especially rent/staffing), adjust pricing, or verify whether higher customer volume is realistic."
			);
		}
		if (fin.paybackMonths() != null && fin.paybackMonths().compareTo(new BigDecimal("36")) > 0) {
			return new RiskItemDto(
					"FINANCIAL",
					"HIGH",
					"paybackMonths > 36",
					"Projected payback period is " + fin.paybackMonths() + " months, indicating prolonged capital recovery exposure.",
					"Explore a smaller initial investment, lower monthly overhead, or phased expansion."
			);
		}
		if (fin.paybackMonths() != null && fin.paybackMonths().compareTo(new BigDecimal("18")) > 0) {
			return new RiskItemDto(
					"FINANCIAL",
					"MEDIUM",
					"18 < paybackMonths <= 36",
					"Projected payback period is " + fin.paybackMonths() + " months (annual ROI: " + fin.annualRoiPercent() + "%).",
					"Maintain a cash reserve covering at least 3-6 months of fixed expenses during ramp-up."
			);
		}
		return new RiskItemDto(
				"FINANCIAL",
				"LOW",
				"profitable == true AND paybackMonths <= 18",
				"Projected monthly profit is " + fin.estimatedMonthlyProfit() + " with estimated payback of " + fin.paybackMonths() + " months.",
				"Stress-test the plan with 20-30% fewer daily customers and include full variable/COGS costs before committing capital."
		);
	}

	private RiskItemDto assessLocation(BigDecimal suitabilityScore, Integer nearbyInstitutions1km) {
		if (suitabilityScore == null) {
			return new RiskItemDto(
					"LOCATION",
					"INSUFFICIENT_DATA",
					"No preliminary suitabilityScore provided",
					"Location suitability score was not supplied.",
					"Query GET /api/locations/recommend for Kommadi or Madhurawada to obtain candidate metrics."
			);
		}
		String instContext = nearbyInstitutions1km == null
				? ""
				: " (" + nearbyInstitutions1km + " mapped institution record(s) within 1km)";
		if (suitabilityScore.compareTo(new BigDecimal("40")) < 0) {
			return new RiskItemDto(
					"LOCATION",
					"HIGH",
					"suitabilityScore < 40 (preliminary heuristic)",
					"Preliminary heuristic suitability score is " + suitabilityScore + "/100" + instContext + ".",
					"Inspect higher-ranked candidate locations and conduct an in-person footfall and visibility check."
			);
		}
		if (suitabilityScore.compareTo(new BigDecimal("70")) < 0) {
			return new RiskItemDto(
					"LOCATION",
					"MEDIUM",
					"40 <= suitabilityScore < 70 (preliminary heuristic)",
					"Preliminary heuristic suitability score is " + suitabilityScore + "/100" + instContext + ".",
					"Check street access, parking, and peak-hour foot traffic; heuristic scores do not capture road-level factors."
			);
		}
		return new RiskItemDto(
				"LOCATION",
				"LOW",
				"suitabilityScore >= 70 (preliminary heuristic)",
				"Preliminary heuristic suitability score is " + suitabilityScore + "/100" + instContext + ".",
				"Confirm lease availability, rent levels, and actual pedestrian flow; heuristic score is not a guaranteed success indicator."
		);
	}

	private RiskItemDto assessDemandUncertainty(Boolean reviewDataAvailable, Integer reviewCount, Integer nearbyInstitutions1km) {
		boolean hasReviews = Boolean.TRUE.equals(reviewDataAvailable) && reviewCount != null && reviewCount >= 20;
		if (!hasReviews) {
			String reason = Boolean.TRUE.equals(reviewDataAvailable) && reviewCount != null
					? "Only " + reviewCount + " customer review(s) available (threshold: 20+)."
					: "No customer review dataset is currently available for local demand validation.";
			return new RiskItemDto(
					"CUSTOMER_DEMAND_UNCERTAINTY",
					"HIGH",
					"reviewDataAvailable == false OR reviewCount < 20",
					reason,
					"Conduct a local customer survey, analyze social/platform reviews when available, or run a low-cost pilot before full launch."
			);
		}
		if (nearbyInstitutions1km != null && nearbyInstitutions1km < 2) {
			return new RiskItemDto(
					"CUSTOMER_DEMAND_UNCERTAINTY",
					"MEDIUM",
					"reviewCount >= 20 AND nearbyInstitutions1km < 2",
					reviewCount + " reviews available, but limited nearby mapped institutional footfall (" + nearbyInstitutions1km + ").",
					"Verify residential density and office/commuter traffic to ensure steady off-peak demand."
			);
		}
		return new RiskItemDto(
				"CUSTOMER_DEMAND_UNCERTAINTY",
				"MEDIUM",
				"reviewCount >= 20 (external demand signals still unverified)",
				reviewCount + " reviews available, though seasonality and willingness-to-pay remain unverified.",
				"Track early conversion rates and repeat customer feedback closely during the first 90 days."
		);
	}

	private RiskItemDto assessOperational(FinancialCalculationDto fin) {
		if (fin == null) {
			return new RiskItemDto(
					"OPERATIONAL",
					"INSUFFICIENT_DATA",
					"No financial expense breakdown provided",
					"Monthly rent, staffing, and operating expense breakdown was not supplied.",
					"Provide monthly expenses to assess fixed-cost burden and operational resilience."
			);
		}
		boolean variableCostAssumed = fin.assumedValues().containsKey("variableCostPerCustomer");
		BigDecimal revenue = fin.estimatedMonthlyRevenue();
		BigDecimal fixedRatio = revenue.compareTo(BigDecimal.ZERO) > 0
				? fin.monthlyFixedExpenses().multiply(new BigDecimal("100")).divide(revenue, 2, RoundingMode.HALF_UP)
				: new BigDecimal("999.00");

		if (fixedRatio.compareTo(new BigDecimal("70")) >= 0) {
			return new RiskItemDto(
					"OPERATIONAL",
					"HIGH",
					"monthlyFixedExpenses / estimatedMonthlyRevenue >= 70%",
					"Fixed operating costs consume " + fixedRatio + "% of projected monthly revenue"
							+ (variableCostAssumed ? " (and variable COGS was not supplied)." : "."),
					"Negotiate flexible rent, optimize shift staffing, and supply actual ingredient/COGS costs before launch."
			);
		}
		if (fixedRatio.compareTo(new BigDecimal("45")) >= 0 || variableCostAssumed) {
			String detail = variableCostAssumed
					? "Fixed costs are " + fixedRatio + "% of projected revenue, and variable cost/COGS per customer was assumed to be 0.00."
					: "Fixed costs are " + fixedRatio + "% of projected monthly revenue.";
			return new RiskItemDto(
					"OPERATIONAL",
					"MEDIUM",
					"fixedCostRatio >= 45% OR variableCostPerCustomer assumed",
					detail,
					"Re-run calculations with realistic variable costs (ingredients, packaging, utilities) and document staffing contingencies."
			);
		}
		return new RiskItemDto(
				"OPERATIONAL",
				"LOW",
				"fixedCostRatio < 45% AND variableCostPerCustomer provided",
				"Fixed costs represent " + fixedRatio + "% of projected monthly revenue, leaving healthy operational cushion.",
				"Establish inventory tracking, supplier backups, and hygiene/licensing compliance checklists."
		);
	}

	private String computeOverallRisk(List<RiskItemDto> risks) {
		long highCount = risks.stream().filter(r -> "HIGH".equals(r.level())).count();
		long mediumCount = risks.stream().filter(r -> "MEDIUM".equals(r.level())).count();
		long dataCount = risks.stream().filter(r -> !"INSUFFICIENT_DATA".equals(r.level())).count();
		if (dataCount == 0) {
			return "INSUFFICIENT_DATA";
		}
		if (highCount >= 2) {
			return "HIGH";
		}
		if (highCount == 1 || mediumCount >= 2) {
			return "MEDIUM";
		}
		return "LOW";
	}

	public record RiskInputs(
			FinancialCalculationDto financials,
			Integer competitorCount500m,
			Integer competitorCount1km,
			BigDecimal suitabilityScore,
			Integer nearbyInstitutions1km,
			Boolean reviewDataAvailable,
			Integer reviewCount
	) {
	}
}
