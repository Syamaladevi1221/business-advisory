package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.BusinessAnalysisDto;
import backend.dto.BusinessAnalysisRequest;
import backend.service.BusinessAnalysisService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/business")
public class BusinessAnalysisController {

	private final BusinessAnalysisService businessAnalysisService;

	public BusinessAnalysisController(BusinessAnalysisService businessAnalysisService) {
		this.businessAnalysisService = businessAnalysisService;
	}

	@PostMapping("/analyze")
	public ResponseEntity<ApiResponse<BusinessAnalysisDto>> analyze(@Valid @RequestBody BusinessAnalysisRequest request) {
		BusinessAnalysisDto result = businessAnalysisService.analyzeBusiness(request);
		return ResponseEntity.ok(ApiResponse.ok(
				result,
				Map.of(
						"generationMode", result.recommendation().generationMode(),
						"llmUsed", result.recommendation().llmUsed(),
						"coordinatesSource", result.coordinatesSource()
				)
		));
	}
}
