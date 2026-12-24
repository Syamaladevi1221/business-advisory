package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.LocationMapDto;
import backend.dto.LocationRecommendationDto;
import backend.service.LocationRecommendationService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

	private final LocationRecommendationService locationRecommendationService;

	public LocationController(LocationRecommendationService locationRecommendationService) {
		this.locationRecommendationService = locationRecommendationService;
	}

	@GetMapping("/recommend")
	public ResponseEntity<ApiResponse<List<LocationRecommendationDto>>> recommendLocations(
			@RequestParam String area,
			@RequestParam(required = false) Integer limit
	) {
		LocationRecommendationService.LocationQueryResult result =
				locationRecommendationService.recommendTopLocations(area, limit);
		return ResponseEntity.ok(ApiResponse.ok(result.items(), result.meta()));
	}

	@GetMapping("/map")
	public ResponseEntity<ApiResponse<LocationMapDto>> getMapLocations(
			@RequestParam(required = false) String area
	) {
		LocationRecommendationService.LocationMapResult result = locationRecommendationService.getMapData(area);
		return ResponseEntity.ok(ApiResponse.ok(result.mapData(), result.meta()));
	}
}
