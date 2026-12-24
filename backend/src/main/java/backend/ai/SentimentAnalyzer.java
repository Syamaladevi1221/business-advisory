package backend.ai;

import java.util.List;

public interface SentimentAnalyzer {

	BatchSentimentResult analyzeBatch(List<String> reviewTexts);

	boolean isPretrainedModelConfigured();

	record SentimentPrediction(
			String label,
			double score,
			String note
	) {
	}

	record BatchSentimentResult(
			List<SentimentPrediction> predictions,
			String analysisMode,
			String modelOrProvider,
			String note
	) {
	}
}
