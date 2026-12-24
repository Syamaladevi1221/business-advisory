package backend.dto;

import java.util.List;

public record LocationMapDto(
		List<LocationRecommendationDto> candidates,
		List<AreaBoundaryDto> areaBoundaries,
		String scoreType,
		String scoreDisclaimer
) {

	public record AreaBoundaryDto(
			Long areaId,
			String areaName,
			String geoJson
	) {
	}
}
