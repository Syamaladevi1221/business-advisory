package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.ReviewAnalysisDto;
import backend.dto.ReviewAnalysisRequest;
import backend.service.ReviewAnalysisService;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

	private final ReviewAnalysisService reviewAnalysisService;

	public ReviewController(ReviewAnalysisService reviewAnalysisService) {
		this.reviewAnalysisService = reviewAnalysisService;
	}

	@PostMapping("/analyze")
	public ResponseEntity<ApiResponse<ReviewAnalysisDto>> analyze(@Valid @RequestBody ReviewAnalysisRequest request) {
		ReviewAnalysisDto result = reviewAnalysisService.analyzeReviews(request.reviews());
		Map<String, Object> meta = new LinkedHashMap<>();
		meta.put("analysisMode", result.analysisMode());
		meta.put("reviewDataAvailable", result.reviewDataAvailable());
		if (request.businessName() != null && !request.businessName().isBlank()) {
			meta.put("businessName", request.businessName().trim());
		}
		return ResponseEntity.ok(ApiResponse.ok(result, meta));
	}
}
