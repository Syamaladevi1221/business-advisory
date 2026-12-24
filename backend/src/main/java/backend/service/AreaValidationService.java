package backend.service;

import backend.exception.InvalidRequestException;
import backend.repository.AreaBoundaryRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AreaValidationService {

	private final AreaBoundaryRepository areaBoundaryRepository;

	public AreaValidationService(AreaBoundaryRepository areaBoundaryRepository) {
		this.areaBoundaryRepository = areaBoundaryRepository;
	}

	public String resolveOptionalArea(String area) {
		String normalized = normalizeBlank(area);
		if (normalized == null) {
			return null;
		}
		return resolveRequiredArea(normalized);
	}

	public String resolveRequiredArea(String area) {
		String normalized = normalizeBlank(area);
		if (normalized == null) {
			throw new InvalidRequestException("Area parameter is required. Supported areas: " + formatSupportedAreas());
		}
		return areaBoundaryRepository.findCanonicalAreaName(normalized)
				.orElseThrow(() -> new InvalidRequestException(
						"Unknown area '" + normalized + "'. Supported areas: " + formatSupportedAreas()
				));
	}

	public List<String> listSupportedAreas() {
		return areaBoundaryRepository.findAllAreaNames();
	}

	private String formatSupportedAreas() {
		List<String> areas = areaBoundaryRepository.findAllAreaNames();
		return areas.isEmpty() ? "none configured" : String.join(", ", areas);
	}

	public static String normalizeBlank(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
