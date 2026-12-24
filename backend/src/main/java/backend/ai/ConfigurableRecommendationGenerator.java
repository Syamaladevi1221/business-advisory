package backend.ai;

import backend.config.AiProperties;
import backend.dto.BusinessAnalysisDto.RecommendationDto;
import backend.dto.LocationRecommendationDto;
import backend.dto.MarketGapDto.PotentialOpportunity;
import backend.dto.RiskAssessmentDto.RiskItemDto;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ConfigurableRecommendationGenerator implements RecommendationGenerator {

	private static final Logger log = LoggerFactory.getLogger(ConfigurableRecommendationGenerator.class);

	private static final String SYSTEM_PROMPT = """
			You are a cautious, evidence-based business advisory assistant.
			Use ONLY the verified facts and calculated metrics provided in the user message.
			Do NOT invent competitor counts, customer reviews, ratings, prices, rent, profit numbers, or locations.
			Clearly distinguish preliminary heuristics (location suitability score, rule-based risk thresholds, lexicon baseline) from validated predictions.
			Explicitly highlight missing data, assumptions, and practical uncertainties.
			Write a concise executive summary under 220 words.
			""";

	private final AiProperties aiProperties;

	public ConfigurableRecommendationGenerator(AiProperties aiProperties) {
		this.aiProperties = aiProperties;
	}

	@Override
	public RecommendationDto generate(RecommendationContext context) {
		List<String> keyFindings = buildKeyFindings(context);
		List<String> nextSteps = buildNextSteps(context);
		List<String> limitations = buildLimitations(context);

		if (aiProperties.isLlmConfigured()) {
			try {
				String narrative = callConfiguredLlm(context, keyFindings, limitations);
				return new RecommendationDto(
						narrative,
						keyFindings,
						nextSteps,
						limitations,
						"EXTERNAL_LLM",
						aiProperties.getProvider() + ":" + (aiProperties.getModel().isBlank() ? "default" : aiProperties.getModel()),
						true
				);
			} catch (Exception ex) {
				log.warn("External LLM API call failed; using structured grounded fallback: {}", ex.getMessage());
				String fallbackSummary = buildGroundedSummary(context);
				return new RecommendationDto(
						fallbackSummary,
						keyFindings,
						nextSteps,
						limitations,
						"STRUCTURED_RULE_BASED_FALLBACK",
						"grounded-rule-summary",
						false
				);
			}
		}

		return new RecommendationDto(
				buildGroundedSummary(context),
				keyFindings,
				nextSteps,
				limitations,
				"STRUCTURED_RULE_BASED_NO_LLM",
				"grounded-rule-summary",
				false
		);
	}

	private String callConfiguredLlm(
			RecommendationContext context,
			List<String> keyFindings,
			List<String> limitations
	) {
		String prompt = buildFactSheetPrompt(context, keyFindings, limitations);
		String provider = aiProperties.getProvider().trim().toLowerCase(Locale.ROOT);

		RestClient client = buildRestClient();
		if ("gemini".equals(provider)) {
			return callGemini(client, prompt);
		}
		if ("openai".equals(provider) || "openai-compatible".equals(provider) || "ollama".equals(provider)) {
			return callOpenAiCompatible(client, prompt);
		}
		throw new IllegalStateException("Unsupported AI_PROVIDER: " + aiProperties.getProvider());
	}

	private RestClient buildRestClient() {
		int timeout = Math.max(1, aiProperties.getTimeoutSeconds());
		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(timeout))
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(Duration.ofSeconds(timeout));
		return RestClient.builder().requestFactory(requestFactory).build();
	}

	private String callOpenAiCompatible(RestClient client, String prompt) {
		RestClient.RequestBodySpec spec = client.post()
				.uri(aiProperties.getApiUrl().trim())
				.contentType(MediaType.APPLICATION_JSON);

		if (aiProperties.getApiKey() != null && !aiProperties.getApiKey().isBlank()) {
			spec = spec.header("Authorization", "Bearer " + aiProperties.getApiKey().trim());
		}

		String model = aiProperties.getModel().isBlank() ? "gpt-4o-mini" : aiProperties.getModel().trim();
		OpenAiChatRequest payload = new OpenAiChatRequest(
				model,
				List.of(
						new OpenAiMessage("system", SYSTEM_PROMPT),
						new OpenAiMessage("user", prompt)
				),
				0.2
		);

		OpenAiChatResponse response = spec.body(payload).retrieve().body(OpenAiChatResponse.class);
		if (response == null || response.choices() == null || response.choices().isEmpty()
				|| response.choices().get(0).message() == null
				|| response.choices().get(0).message().content() == null
				|| response.choices().get(0).message().content().isBlank()) {
			throw new IllegalStateException("External LLM returned an empty response.");
		}
		return response.choices().get(0).message().content().trim();
	}

	private String callGemini(RestClient client, String prompt) {
		RestClient.RequestBodySpec spec = client.post()
				.uri(aiProperties.getApiUrl().trim())
				.contentType(MediaType.APPLICATION_JSON);

		if (aiProperties.getApiKey() != null && !aiProperties.getApiKey().isBlank()) {
			spec = spec.header("x-goog-api-key", aiProperties.getApiKey().trim());
		}

		GeminiRequest payload = new GeminiRequest(
				List.of(new GeminiContent(List.of(new GeminiPart(SYSTEM_PROMPT + "\n\n" + prompt))))
		);

		GeminiResponse response = spec.body(payload).retrieve().body(GeminiResponse.class);
		if (response == null || response.candidates() == null || response.candidates().isEmpty()
				|| response.candidates().get(0).content() == null
				|| response.candidates().get(0).content().parts() == null
				|| response.candidates().get(0).content().parts().isEmpty()
				|| response.candidates().get(0).content().parts().get(0).text() == null
				|| response.candidates().get(0).content().parts().get(0).text().isBlank()) {
			throw new IllegalStateException("Gemini API returned an empty response.");
		}
		return response.candidates().get(0).content().parts().get(0).text().trim();
	}

	private String buildFactSheetPrompt(
			RecommendationContext context,
			List<String> keyFindings,
			List<String> limitations
	) {
		StringBuilder sb = new StringBuilder();
		sb.append("Business Type: ").append(context.businessType()).append('\n');
		sb.append("Target Area: ").append(context.targetArea() == null ? "Not specified" : context.targetArea()).append('\n');
		if (context.analyzedLatitude() != null && context.analyzedLongitude() != null) {
			sb.append("Coordinates Analyzed: ")
					.append(context.analyzedLatitude()).append(", ").append(context.analyzedLongitude())
					.append(" (source: ").append(context.coordinatesSource()).append(")\n");
		}
		sb.append("\nGrounded Findings:\n");
		for (String finding : keyFindings) {
			sb.append("- ").append(finding).append('\n');
		}
		sb.append("\nKnown Limitations & Uncertainties:\n");
		for (String limitation : limitations) {
			sb.append("- ").append(limitation).append('\n');
		}
		sb.append("\nWrite a clear, grounded business recommendation using ONLY the facts above.");
		return sb.toString();
	}

	private String buildGroundedSummary(RecommendationContext context) {
		StringBuilder sb = new StringBuilder();
		sb.append("Grounded analysis for '").append(context.businessType()).append("'");
		if (context.targetArea() != null) {
			sb.append(" in ").append(context.targetArea());
		}
		sb.append(": ");

		if (context.topRecommendedLocations() != null && !context.topRecommendedLocations().isEmpty()) {
			LocationRecommendationDto top = context.topRecommendedLocations().get(0);
			sb.append("The top-ranked candidate location is #").append(top.candidateId())
					.append(" (preliminary heuristic score ").append(top.suitabilityScore()).append("/100). ");
		}
		if (context.competitorAnalysis() != null) {
			sb.append("Within 1 km of the analyzed point there are ")
					.append(context.competitorAnalysis().countWithin1km())
					.append(" mapped competitor(s) (density: ").append(context.competitorAnalysis().densityLevel()).append("). ");
		}
		if (context.financialFeasibility() != null) {
			sb.append("Based on supplied financial inputs, projected monthly profit is ")
					.append(context.financialFeasibility().estimatedMonthlyProfit())
					.append(" (break-even status: ").append(context.financialFeasibility().breakEvenStatus()).append("). ");
		}
		if (context.riskAssessment() != null) {
			sb.append("Overall rule-based risk level is ").append(context.riskAssessment().overallRiskLevel()).append(". ");
		}
		if (context.reviewAnalysis() == null || !context.reviewAnalysis().reviewDataAvailable()) {
			sb.append("No customer review data was available, so local sentiment and unmet preferences remain unverified.");
		}
		return sb.toString().trim();
	}

	private List<String> buildKeyFindings(RecommendationContext context) {
		List<String> findings = new ArrayList<>();
		if (context.competitorAnalysis() != null) {
			var c = context.competitorAnalysis();
			findings.add(String.format(
					"Mapped competitors: %d within 500m, %d within 1km, %d within 2km (density: %s; %d matched with restaurant attributes, %d coordinate-only).",
					c.countWithin500m(), c.countWithin1km(), c.countWithin2km(), c.densityLevel(),
					c.matchedWithRestaurantDetailsCount(), c.unmatchedCoordinateOnlyCount()
			));
			if (c.ratingSummary().ratedCompetitorCount() > 0) {
				findings.add(String.format(
						"Average rating across %d rated nearby competitor(s): %.2f (range %.2f to %.2f).",
						c.ratingSummary().ratedCompetitorCount(),
						c.ratingSummary().averageRating(),
						c.ratingSummary().minRating(),
						c.ratingSummary().maxRating()
				));
			}
		}
		if (context.topRecommendedLocations() != null && !context.topRecommendedLocations().isEmpty()) {
			LocationRecommendationDto top = context.topRecommendedLocations().get(0);
			findings.add(String.format(
					"Top candidate in %s is candidateId=%d (%.5f, %.5f) with preliminary heuristic score %.2f/100 (%d restaurants, %d schools, %d colleges, %d universities within 1km).",
					top.areaName(), top.candidateId(), top.latitude(), top.longitude(), top.suitabilityScore(),
					top.restaurants1km(), top.schools1km(), top.colleges1km(), top.universities1km()
			));
		}
		if (context.reviewAnalysis() != null && context.reviewAnalysis().reviewDataAvailable()) {
			var r = context.reviewAnalysis();
			findings.add(String.format(
					"Analyzed %d submitted review(s) (%s): %d positive, %d negative, %d neutral.",
					r.totalReviewsAnalyzed(), r.analysisMode(),
					r.sentimentSummary().positiveCount(),
					r.sentimentSummary().negativeCount(),
					r.sentimentSummary().neutralCount()
			));
		} else {
			findings.add("No customer review data was available for sentiment or complaint analysis.");
		}
		if (context.marketGapAnalysis() != null && !context.marketGapAnalysis().potentialOpportunities().isEmpty()) {
			List<String> titles = context.marketGapAnalysis().potentialOpportunities().stream()
					.map(PotentialOpportunity::title)
					.toList();
			findings.add("Potential opportunities identified (unproven hypotheses): " + String.join("; ", titles) + ".");
		}
		if (context.financialFeasibility() != null) {
			var f = context.financialFeasibility();
			findings.add(String.format(
					"Financial projection: monthly revenue=%s, total monthly expenses=%s, monthly profit=%s, break-even status=%s, annual ROI=%s%%.",
					f.estimatedMonthlyRevenue(), f.totalMonthlyExpenses(), f.estimatedMonthlyProfit(),
					f.breakEvenStatus(), f.annualRoiPercent()
			));
		}
		if (context.riskAssessment() != null) {
			findings.add("Rule-based overall risk level: " + context.riskAssessment().overallRiskLevel()
					+ " (" + context.riskAssessment().insufficientDataCount() + " category/categories with insufficient data).");
		}
		return findings;
	}

	private List<String> buildNextSteps(RecommendationContext context) {
		List<String> steps = new ArrayList<>();
		if (context.topRecommendedLocations() != null && !context.topRecommendedLocations().isEmpty()) {
			steps.add("Inspect the top candidate location(s) in person for rent rates, street visibility, parking, and peak-hour foot traffic.");
		}
		if (context.reviewAnalysis() == null || !context.reviewAnalysis().reviewDataAvailable()) {
			steps.add("Collect real local customer reviews or run a short survey to validate demand before investing.");
		}
		if (context.financialFeasibility() != null && context.financialFeasibility().assumedValues().containsKey("variableCostPerCustomer")) {
			steps.add("Re-run financial feasibility with actual variable cost/COGS per customer (ingredients, packaging, delivery fees).");
		}
		if (context.riskAssessment() != null) {
			for (RiskItemDto risk : context.riskAssessment().risks()) {
				if ("HIGH".equals(risk.level())) {
					steps.add("Mitigate " + risk.category() + " risk: " + risk.suggestedMitigation());
				}
			}
		}
		if (steps.isEmpty()) {
			steps.add("Provide target area/coordinates, financial estimates, and real customer reviews for a complete multi-factor assessment.");
		}
		return steps;
	}

	private List<String> buildLimitations(RecommendationContext context) {
		List<String> limitations = new ArrayList<>();
		limitations.add("Location suitability scores are preliminary weighted heuristics based on existing PostGIS counts, not validated predictions of business success.");
		limitations.add("Educational institution counts reflect dataset rows and are not guaranteed to represent unique deduplicated campuses.");
		limitations.add("Risk assessment uses transparent rule-based thresholds, not a trained ML model.");
		if (context.competitorAnalysis() != null && context.competitorAnalysis().unmatchedCoordinateOnlyCount() > 0) {
			limitations.add(context.competitorAnalysis().unmatchedCoordinateOnlyCount()
					+ " nearby coordinate record(s) did not match a row by exact name in public.restaurants, so ratings/prices are incomplete.");
		}
		if (context.reviewAnalysis() == null || !context.reviewAnalysis().reviewDataAvailable()) {
			limitations.add("No customer review table exists in PostgreSQL and no reviews were submitted; demand uncertainty remains high.");
		} else if (!"PRETRAINED_NLP_SERVICE".equals(context.reviewAnalysis().analysisMode())) {
			limitations.add("Sentiment analysis used a transparent keyword/lexicon baseline because no external pretrained NLP service URL is configured.");
		}
		if (context.financialFeasibility() != null && !context.financialFeasibility().assumedValues().isEmpty()) {
			limitations.add("Financial calculation includes default assumed values: "
					+ String.join(", ", context.financialFeasibility().assumedValues().keySet()) + ".");
		}
		if (!aiProperties.isLlmConfigured()) {
			limitations.add("No external LLM API is configured (AI_PROVIDER/AI_API_URL), so the summary was generated deterministically from computed facts.");
		}
		return limitations;
	}

	public record OpenAiMessage(String role, String content) {
	}

	public record OpenAiChatRequest(String model, List<OpenAiMessage> messages, double temperature) {
	}

	public record OpenAiChoice(OpenAiMessage message) {
	}

	public record OpenAiChatResponse(List<OpenAiChoice> choices) {
	}

	public record GeminiPart(String text) {
	}

	public record GeminiContent(List<GeminiPart> parts) {
	}

	public record GeminiRequest(List<GeminiContent> contents) {
	}

	public record GeminiCandidate(GeminiContent content) {
	}

	public record GeminiResponse(List<GeminiCandidate> candidates) {
	}
}
