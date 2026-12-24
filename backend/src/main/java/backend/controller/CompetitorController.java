package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.CompetitorAnalysisDto;
import backend.service.CompetitorAnalysisService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/competitors")
public class CompetitorController {

	private final CompetitorAnalysisService competitorAnalysisService;

	public CompetitorController(CompetitorAnalysisService competitorAnalysisService) {
		this.competitorAnalysisService = competitorAnalysisService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<CompetitorAnalysisDto>> getCompetitors(
			@RequestParam double latitude,
			@RequestParam double longitude,
			@RequestParam(required = false) Double radiusMeters
	) {
		CompetitorAnalysisService.CompetitorAnalysisResult result =
				competitorAnalysisService.analyzeCompetitors(latitude, longitude, radiusMeters);
		return ResponseEntity.ok(ApiResponse.ok(result.analysis(), result.meta()));
	}
}
