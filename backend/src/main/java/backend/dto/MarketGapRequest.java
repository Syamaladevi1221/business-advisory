package backend.dto;

import jakarta.validation.constraints.Size;
import java.util.List;

public record MarketGapRequest(
		Double latitude,
		Double longitude,
		String area,
		String targetBusinessType,
		@Size(max = 500, message = "A maximum of 500 reviews can be analyzed per request.")
		List<String> reviews
) {
}
