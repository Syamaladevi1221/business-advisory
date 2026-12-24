package backend.dto;

public record InstitutionDto(
		Long institutionId,
		String name,
		String institutionType,
		Double latitude,
		Double longitude,
		boolean hasCoordinates
) {
}
