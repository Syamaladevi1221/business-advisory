package backend.ai;

import backend.config.NlpProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ConfigurableSentimentAnalyzer implements SentimentAnalyzer {

	private static final Logger log = LoggerFactory.getLogger(ConfigurableSentimentAnalyzer.class);

	private static final Set<String> POSITIVE_WORDS = Set.of(
			"good", "great", "excellent", "amazing", "tasty", "delicious", "fresh", "fast",
			"quick", "clean", "hygienic", "friendly", "polite", "affordable", "worth", "value",
			"best", "love", "loved", "nice", "awesome", "generous", "hot", "authentic", "crispy"
	);

	private static final Set<String> NEGATIVE_WORDS = Set.of(
			"bad", "worst", "poor", "slow", "late", "delay", "delayed", "cold", "stale",
			"dirty", "unhygienic", "rude", "expensive", "overpriced", "costly", "bland",
			"salty", "oily", "small", "less", "tiny", "missing", "wrong", "disappointed",
			"terrible", "awful", "noisy", "crowded", "parking", "wait", "waiting"
	);

	private final NlpProperties nlpProperties;

	public ConfigurableSentimentAnalyzer(NlpProperties nlpProperties) {
		this.nlpProperties = nlpProperties;
	}

	@Override
	public boolean isPretrainedModelConfigured() {
		return nlpProperties.isConfigured();
	}

	@Override
	public BatchSentimentResult analyzeBatch(List<String> reviewTexts) {
		if (reviewTexts == null || reviewTexts.isEmpty()) {
			return new BatchSentimentResult(
					List.of(),
					"NO_REVIEWS_PROVIDED",
					"none",
					"No customer review texts were supplied; no sentiment results were generated."
			);
		}

		if (nlpProperties.isConfigured()) {
			try {
				return callExternalPretrainedService(reviewTexts);
			} catch (Exception ex) {
				log.warn("External NLP service call failed; falling back to transparent lexicon baseline: {}", ex.getMessage());
				BatchSentimentResult fallback = analyzeWithLexiconBaseline(reviewTexts);
				return new BatchSentimentResult(
						fallback.predictions(),
						"LEXICON_BASELINE_FALLBACK",
						"lexicon-baseline",
						"Configured external pretrained NLP service was unreachable; used transparent keyword/lexicon baseline instead of an ML prediction."
				);
			}
		}

		return analyzeWithLexiconBaseline(reviewTexts);
	}

	private BatchSentimentResult callExternalPretrainedService(List<String> reviewTexts) {
		HttpClient httpClient = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(Math.max(1, nlpProperties.getTimeoutSeconds())))
				.build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(Duration.ofSeconds(Math.max(1, nlpProperties.getTimeoutSeconds())));

		RestClient.Builder builder = RestClient.builder().requestFactory(requestFactory);
		RestClient client = builder.build();

		RestClient.RequestBodySpec requestSpec = client.post()
				.uri(nlpProperties.getServiceUrl().trim())
				.contentType(MediaType.APPLICATION_JSON);

		if (nlpProperties.getApiKey() != null && !nlpProperties.getApiKey().isBlank()) {
			requestSpec = requestSpec.header("Authorization", "Bearer " + nlpProperties.getApiKey().trim());
		}

		ExternalSentimentResponse response = requestSpec
				.body(new ExternalSentimentRequest(reviewTexts))
				.retrieve()
				.body(ExternalSentimentResponse.class);

		if (response == null || response.results() == null || response.results().size() != reviewTexts.size()) {
			throw new IllegalStateException("External NLP service returned an unexpected response payload.");
		}

		List<SentimentPrediction> predictions = new ArrayList<>(response.results().size());
		for (ExternalSentimentItem item : response.results()) {
			String normalizedLabel = normalizeLabel(item.label());
			double score = item.score() == null ? 0.0 : round2(item.score());
			predictions.add(new SentimentPrediction(normalizedLabel, score, "Returned by configured pretrained NLP service."));
		}

		String modelName = response.model() != null && !response.model().isBlank()
				? response.model()
				: nlpProperties.getModelName();

		return new BatchSentimentResult(
				predictions,
				"PRETRAINED_NLP_SERVICE",
				modelName,
				"Sentiment classifications returned by the configured external pretrained NLP REST service."
		);
	}

	private BatchSentimentResult analyzeWithLexiconBaseline(List<String> reviewTexts) {
		List<SentimentPrediction> predictions = new ArrayList<>(reviewTexts.size());
		for (String text : reviewTexts) {
			String lower = text == null ? "" : text.toLowerCase(Locale.ROOT);
			String[] tokens = lower.split("[^a-z]+");
			int positiveHits = 0;
			int negativeHits = 0;
			for (String token : tokens) {
				if (POSITIVE_WORDS.contains(token)) {
					positiveHits++;
				}
				if (NEGATIVE_WORDS.contains(token)) {
					negativeHits++;
				}
			}
			int net = positiveHits - negativeHits;
			String label = net > 0 ? "POSITIVE" : (net < 0 ? "NEGATIVE" : "NEUTRAL");
			int totalHits = positiveHits + negativeHits;
			double score = totalHits == 0 ? 0.0 : round2((double) Math.abs(net) / totalHits);
			predictions.add(new SentimentPrediction(label, score, "Lexicon baseline (positiveHits=" + positiveHits + ", negativeHits=" + negativeHits + ")."));
		}
		return new BatchSentimentResult(
				predictions,
				"LEXICON_BASELINE_NO_PRETRAINED_MODEL",
				"keyword-lexicon-baseline",
				"No pretrained NLP service URL (NLP_SERVICE_URL) is configured. Results use a transparent keyword/lexicon baseline, not a pretrained ML model."
		);
	}

	private String normalizeLabel(String raw) {
		if (raw == null) {
			return "NEUTRAL";
		}
		String upper = raw.trim().toUpperCase(Locale.ROOT);
		if (upper.startsWith("POS") || upper.contains("5 STAR") || upper.contains("4 STAR")) {
			return "POSITIVE";
		}
		if (upper.startsWith("NEG") || upper.contains("1 STAR") || upper.contains("2 STAR")) {
			return "NEGATIVE";
		}
		return "NEUTRAL";
	}

	private static double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	public record ExternalSentimentRequest(List<String> texts) {
	}

	public record ExternalSentimentItem(String label, Double score) {
	}

	public record ExternalSentimentResponse(String model, List<ExternalSentimentItem> results) {
	}
}
