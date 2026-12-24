package backend.service;

import backend.ai.SentimentAnalyzer;
import backend.ai.SentimentAnalyzer.BatchSentimentResult;
import backend.ai.SentimentAnalyzer.SentimentPrediction;
import backend.dto.ReviewAnalysisDto;
import backend.dto.ReviewAnalysisDto.AnalyzedReviewItem;
import backend.dto.ReviewAnalysisDto.SentimentSummary;
import backend.dto.ReviewAnalysisDto.ThemeCount;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class ReviewAnalysisService {

	private static final Set<String> STOP_WORDS = Set.of(
			"the", "and", "for", "with", "that", "this", "was", "were", "are", "but", "not",
			"have", "has", "had", "very", "too", "from", "they", "them", "their", "there",
			"here", "what", "when", "where", "which", "would", "could", "should", "been",
			"being", "also", "just", "only", "really", "food", "place", "order", "ordered",
			"restaurant", "good", "bad", "great", "much", "more", "some", "into",
			"about", "after", "before", "because", "while", "will", "your", "our", "you",
			"one", "two", "all", "can", "get", "got", "out", "time", "even", "like"
	);

	private static final Map<String, List<String>> COMPLAINT_THEMES = Map.of(
			"SLOW_SERVICE_OR_DELIVERY", List.of("slow", "late", "delay", "delayed", "wait", "waiting", "hour"),
			"PRICING_VALUE", List.of("expensive", "overpriced", "costly", "pricey", "high price"),
			"HYGIENE_CLEANLINESS", List.of("dirty", "unhygienic", "clean", "cockroach", "hair", "smell", "stale"),
			"FOOD_QUALITY_TASTE", List.of("cold", "bland", "salty", "oily", "burnt", "undercooked", "tasteless"),
			"PORTION_OR_PACKAGING", List.of("small", "tiny", "less quantity", "portion", "leak", "leaking", "spill", "packaging"),
			"STAFF_SERVICE", List.of("rude", "unfriendly", "arrogant", "staff", "behavior", "attitude"),
			"SEATING_OR_PARKING", List.of("crowded", "noisy", "parking", "seating", "space")
	);

	private static final Map<String, List<String>> PREFERENCE_THEMES = Map.of(
			"TASTE_AND_QUALITY", List.of("tasty", "delicious", "fresh", "authentic", "crispy", "hot", "flavor", "flavour"),
			"AFFORDABILITY_VALUE", List.of("affordable", "value", "budget", "reasonable", "worth", "pocket"),
			"FAST_SERVICE", List.of("fast", "quick", "timely", "prompt"),
			"HYGIENE_AMBIENCE", List.of("clean", "hygienic", "ambience", "ambiance", "neat", "cozy"),
			"PORTION_SIZE", List.of("generous", "huge", "filling", "portion", "quantity"),
			"STAFF_HOSPITALITY", List.of("friendly", "polite", "helpful", "hospitable", "courteous")
	);

	private final SentimentAnalyzer sentimentAnalyzer;

	public ReviewAnalysisService(SentimentAnalyzer sentimentAnalyzer) {
		this.sentimentAnalyzer = sentimentAnalyzer;
	}

	public ReviewAnalysisDto analyzeReviews(List<String> rawReviews) {
		List<String> cleanedReviews = rawReviews == null
				? List.of()
				: rawReviews.stream()
				.filter(r -> r != null && !r.isBlank())
				.map(String::trim)
				.toList();

		if (cleanedReviews.isEmpty()) {
			return new ReviewAnalysisDto(
					false,
					0,
					"NO_REVIEWS_AVAILABLE",
					sentimentAnalyzer.isPretrainedModelConfigured() ? "configured-external-nlp" : "none",
					"No customer review dataset is stored in PostgreSQL and no review texts were submitted. No sentiment metrics were fabricated.",
					new SentimentSummary(0, 0, 0, 0.0, 0.0, 0.0),
					List.of(),
					List.of(),
					Map.of(),
					List.of()
			);
		}

		BatchSentimentResult batch = sentimentAnalyzer.analyzeBatch(cleanedReviews);
		List<SentimentPrediction> predictions = batch.predictions();

		int positive = 0;
		int negative = 0;
		int neutral = 0;
		List<AnalyzedReviewItem> analyzedItems = new ArrayList<>(cleanedReviews.size());
		List<String> negativeTexts = new ArrayList<>();
		List<String> positiveTexts = new ArrayList<>();

		for (int i = 0; i < cleanedReviews.size(); i++) {
			String text = cleanedReviews.get(i);
			SentimentPrediction prediction = predictions.get(i);
			switch (prediction.label()) {
				case "POSITIVE" -> {
					positive++;
					positiveTexts.add(text);
				}
				case "NEGATIVE" -> {
					negative++;
					negativeTexts.add(text);
				}
				default -> neutral++;
			}
			analyzedItems.add(new AnalyzedReviewItem(text, prediction.label(), prediction.score(), prediction.note()));
		}

		int total = cleanedReviews.size();
		SentimentSummary summary = new SentimentSummary(
				positive,
				negative,
				neutral,
				percent(positive, total),
				percent(negative, total),
				percent(neutral, total)
		);

		List<ThemeCount> complaints = extractThemes(negativeTexts, COMPLAINT_THEMES);
		List<ThemeCount> preferences = extractThemes(positiveTexts, PREFERENCE_THEMES);
		Map<String, Long> topKeywords = extractTopKeywords(cleanedReviews, 15);

		return new ReviewAnalysisDto(
				true,
				total,
				batch.analysisMode(),
				batch.modelOrProvider(),
				batch.note(),
				summary,
				complaints,
				preferences,
				topKeywords,
				analyzedItems
		);
	}

	private List<ThemeCount> extractThemes(List<String> texts, Map<String, List<String>> themeKeywords) {
		if (texts.isEmpty()) {
			return List.of();
		}
		List<ThemeCount> found = new ArrayList<>();
		for (Map.Entry<String, List<String>> entry : themeKeywords.entrySet()) {
			int mentions = 0;
			List<String> matched = new ArrayList<>();
			for (String text : texts) {
				String lower = text.toLowerCase(Locale.ROOT);
				boolean hit = false;
				for (String keyword : entry.getValue()) {
					if (lower.contains(keyword)) {
						hit = true;
						if (!matched.contains(keyword)) {
							matched.add(keyword);
						}
					}
				}
				if (hit) {
					mentions++;
				}
			}
			if (mentions > 0) {
				matched.sort(String::compareTo);
				found.add(new ThemeCount(entry.getKey(), mentions, matched));
			}
		}
		found.sort(Comparator.comparingInt(ThemeCount::mentionCount).reversed()
				.thenComparing(ThemeCount::theme));
		return found;
	}

	private Map<String, Long> extractTopKeywords(List<String> texts, int limit) {
		Map<String, Long> counts = new LinkedHashMap<>();
		for (String text : texts) {
			String[] tokens = text.toLowerCase(Locale.ROOT).split("[^a-z]+");
			for (String token : tokens) {
				if (token.length() >= 3 && !STOP_WORDS.contains(token)) {
					counts.merge(token, 1L, Long::sum);
				}
			}
		}
		return counts.entrySet().stream()
				.sorted(Map.Entry.<String, Long>comparingByValue().reversed()
						.thenComparing(Map.Entry::getKey))
				.limit(limit)
				.collect(LinkedHashMap::new, (m, e) -> m.put(e.getKey(), e.getValue()), Map::putAll);
	}

	private static double percent(int count, int total) {
		if (total == 0) {
			return 0.0;
		}
		return Math.round(((double) count * 10000.0) / total) / 100.0;
	}
}
