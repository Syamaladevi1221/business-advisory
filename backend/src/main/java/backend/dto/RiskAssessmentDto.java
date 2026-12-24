package backend.dto;

import java.util.List;

public record RiskAssessmentDto(
		String overallRiskLevel,
		String assessmentMethod,
		String disclaimer,
		int insufficientDataCount,
		List<RiskItemDto> risks
) {

	public record RiskItemDto(
			String category,
			String level,
			String ruleTriggered,
			String explanation,
			String suggestedMitigation
	) {
	}
}
