package backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import backend.ai.RecommendationGenerator.RecommendationContext;
import backend.config.AiProperties;
import backend.config.NlpProperties;
import java.util.List;
import org.junit.jupiter.api.Test;

class AiFallbackTests {

	@Test
	void sentimentAnalyzerFallsBackGracefullyWhenExternalUrlIsUnreachable() {
		NlpProperties props = new NlpProperties();
		props.setServiceUrl("http://127.0.0.1:1/unreachable-nlp");
		props.setTimeoutSeconds(1);

		ConfigurableSentimentAnalyzer analyzer = new ConfigurableSentimentAnalyzer(props);
		var result = analyzer.analyzeBatch(List.of("Tasty fresh food", "Late cold delivery"));

		assertThat(result.analysisMode()).isEqualTo("LEXICON_BASELINE_FALLBACK");
		assertThat(result.predictions()).hasSize(2);
		assertThat(result.predictions().get(0).label()).isEqualTo("POSITIVE");
		assertThat(result.predictions().get(1).label()).isEqualTo("NEGATIVE");
	}

	@Test
	void recommendationGeneratorFallsBackGracefullyWhenLlmUrlIsUnreachable() {
		AiProperties props = new AiProperties();
		props.setProvider("openai-compatible");
		props.setApiUrl("http://127.0.0.1:1/unreachable-llm");
		props.setTimeoutSeconds(1);

		ConfigurableRecommendationGenerator generator = new ConfigurableRecommendationGenerator(props);
		RecommendationContext context = new RecommendationContext(
				"Cafe", "Kommadi", 17.83, 83.35, "USER_PROVIDED",
				null, null, null, List.of(), null, null
		);

		var rec = generator.generate(context);

		assertThat(rec.llmUsed()).isFalse();
		assertThat(rec.generationMode()).isEqualTo("STRUCTURED_RULE_BASED_FALLBACK");
		assertThat(rec.summary()).contains("Cafe").contains("Kommadi");
		assertThat(rec.uncertaintiesAndLimitations()).isNotEmpty();
	}
}
