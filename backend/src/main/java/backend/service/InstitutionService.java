package backend.service;

import backend.dto.InstitutionDto;
import backend.entity.EducationalInstitution;
import backend.exception.InvalidRequestException;
import backend.repository.EducationalInstitutionRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class InstitutionService {

	private static final Set<String> SUPPORTED_TYPES = Set.of("school", "college", "university");

	private final EducationalInstitutionRepository institutionRepository;
	private final AreaValidationService areaValidationService;

	public InstitutionService(
			EducationalInstitutionRepository institutionRepository,
			AreaValidationService areaValidationService
	) {
		this.institutionRepository = institutionRepository;
		this.areaValidationService = areaValidationService;
	}

	public InstitutionQueryResult getInstitutions(String area, String type) {
		String canonicalArea = areaValidationService.resolveOptionalArea(area);
		String normalizedType = normalizeType(type);

		List<InstitutionDto> items = institutionRepository
				.findFiltered(canonicalArea, normalizedType)
				.stream()
				.map(this::toDto)
				.toList();

		long withCoordinates = items.stream().filter(InstitutionDto::hasCoordinates).count();
		Map<String, Long> countByType = new TreeMap<>();
		for (InstitutionDto item : items) {
			String key = item.institutionType() == null ? "unspecified" : item.institutionType().toLowerCase(Locale.ROOT);
			countByType.merge(key, 1L, Long::sum);
		}

		Map<String, Object> meta = new LinkedHashMap<>();
		meta.put("total", items.size());
		meta.put("withCoordinates", withCoordinates);
		meta.put("withoutCoordinates", items.size() - withCoordinates);
		meta.put("countsByType", countByType);
		if (canonicalArea != null) {
			meta.put("area", canonicalArea);
			meta.put("areaFilterMethod", "PostGIS ST_Covers against public.area_boundaries (SRID 4326)");
		}
		if (normalizedType != null) {
			meta.put("type", normalizedType);
		}
		meta.put("dataNote", "Institution records are dataset rows from public.educational_institutions and are not guaranteed to represent unique deduplicated campuses.");

		return new InstitutionQueryResult(items, meta);
	}

	private String normalizeType(String type) {
		String normalized = AreaValidationService.normalizeBlank(type);
		if (normalized == null) {
			return null;
		}
		String lower = normalized.toLowerCase(Locale.ROOT);
		if (!SUPPORTED_TYPES.contains(lower)) {
			throw new InvalidRequestException(
					"Unknown institution type '" + normalized + "'. Supported types: college, school, university"
			);
		}
		return lower;
	}

	private InstitutionDto toDto(EducationalInstitution institution) {
		boolean hasCoords = institution.getLatitude() != null && institution.getLongitude() != null;
		return new InstitutionDto(
				institution.getInstitutionId(),
				institution.getName(),
				institution.getInstitutionType(),
				institution.getLatitude(),
				institution.getLongitude(),
				hasCoords
		);
	}

	public record InstitutionQueryResult(List<InstitutionDto> items, Map<String, Object> meta) {
	}
}
