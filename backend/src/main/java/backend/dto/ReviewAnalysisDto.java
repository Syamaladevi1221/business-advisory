package backend.dto;

import java.util.List;
import java.util.Map;

public record ReviewAnalysisDto(
		boolean reviewDataAvailable,
		int totalReviewsAnalyzed,
		String analysisMode,
		String modelOrProvider,
		String analysisNote,
		SentimentSummary sentimentSummary,
		List<ThemeCount> commonComplaints,
		List<ThemeCount> recurringPreferences,
		Map<String, Long> topKeywords,
		List<AnalyzedReviewItem> reviews
) {

	public record SentimentSummary(
			int positiveCount,
			int negativeCount,
			int neutralCount,
			double positivePercent,
			double negativePercent,
			double neutralPercent
	) {
	}

	public record ThemeCount(
			String theme,
			int mentionCount,
			List<String> matchedKeywords
	) {
	}

	public record AnalyzedReviewItem(
			String text,
			String sentiment,
			double score,
			String note
	) {
	}
}
