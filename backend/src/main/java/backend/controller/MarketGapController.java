package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.MarketGapDto;
import backend.dto.MarketGapRequest;
import backend.service.MarketGapDiscoveryService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/market-gaps")
public class MarketGapController {

	private final MarketGapDiscoveryService marketGapDiscoveryService;

	public MarketGapController(MarketGapDiscoveryService marketGapDiscoveryService) {
		this.marketGapDiscoveryService = marketGapDiscoveryService;
	}

	@PostMapping("/analyze")
	public ResponseEntity<ApiResponse<MarketGapDto>> analyze(@Valid @RequestBody MarketGapRequest request) {
		MarketGapDto result = marketGapDiscoveryService.discoverGaps(request);
		return ResponseEntity.ok(ApiResponse.ok(
				result,
				Map.of(
						"status", result.status(),
						"opportunityCount", result.potentialOpportunities().size(),
						"disclaimer", MarketGapDiscoveryService.DISCLAIMER
				)
		));
	}
}
