package backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.ai.ConfigurableSentimentAnalyzer;
import backend.config.NlpProperties;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReviewAnalysisServiceTest {

	private final ReviewAnalysisService service =
			new ReviewAnalysisService(new ConfigurableSentimentAnalyzer(new NlpProperties()));

	@Test
	void returnsNoDataWhenReviewsAreEmptyWithoutFabricatingResults() {
		var result = service.analyzeReviews(List.of());

		assertThat(result.reviewDataAvailable()).isFalse();
		assertThat(result.totalReviewsAnalyzed()).isEqualTo(0);
		assertThat(result.analysisMode()).isEqualTo("NO_REVIEWS_AVAILABLE");
		assertThat(result.sentimentSummary().positiveCount()).isZero();
		assertThat(result.sentimentSummary().negativeCount()).isZero();
	}

	@Test
	void analyzesSentimentComplaintsPreferencesWithTransparentBaselineLabel() {
		var result = service.analyzeReviews(List.of(
				"Very tasty biryani and fast delivery, affordable price",
				"Delivery was late and food arrived cold, expensive and small portion",
				"Average meal"
		));

		assertThat(result.reviewDataAvailable()).isTrue();
		assertThat(result.totalReviewsAnalyzed()).isEqualTo(3);
		assertThat(result.analysisMode()).isEqualTo("LEXICON_BASELINE_NO_PRETRAINED_MODEL");
		assertThat(result.sentimentSummary().positiveCount()).isEqualTo(1);
		assertThat(result.sentimentSummary().negativeCount()).isEqualTo(1);
		assertThat(result.sentimentSummary().neutralCount()).isEqualTo(1);
		assertThat(result.commonComplaints()).extracting("theme").contains("SLOW_SERVICE_OR_DELIVERY", "PRICING_VALUE");
		assertThat(result.recurringPreferences()).extracting("theme").contains("TASTE_AND_QUALITY", "AFFORDABILITY_VALUE");
	}
}
