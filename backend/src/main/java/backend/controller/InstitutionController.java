package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.InstitutionDto;
import backend.service.InstitutionService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/institutions")
public class InstitutionController {

	private final InstitutionService institutionService;

	public InstitutionController(InstitutionService institutionService) {
		this.institutionService = institutionService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<InstitutionDto>>> getInstitutions(
			@RequestParam(required = false) String area,
			@RequestParam(required = false) String type
	) {
		InstitutionService.InstitutionQueryResult result = institutionService.getInstitutions(area, type);
		return ResponseEntity.ok(ApiResponse.ok(result.items(), result.meta()));
	}
}
