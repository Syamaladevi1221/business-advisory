package backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.entity.EducationalInstitution;
import backend.exception.InvalidRequestException;
import backend.repository.AreaBoundaryRepository;
import backend.repository.EducationalInstitutionRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InstitutionServiceTest {

	@Mock
	private EducationalInstitutionRepository institutionRepository;

	@Mock
	private AreaBoundaryRepository areaBoundaryRepository;

	private InstitutionService institutionService;

	@BeforeEach
	void setUp() {
		AreaValidationService areaValidationService = new AreaValidationService(areaBoundaryRepository);
		institutionService = new InstitutionService(institutionRepository, areaValidationService);
	}

	@Test
	void getInstitutionsGroupsCountsByTypeAndIncludesDataNote() {
		EducationalInstitution school = new EducationalInstitution(1L, 17.81, 83.35, "Model School", "school");
		EducationalInstitution college = new EducationalInstitution(2L, 17.82, 83.36, "Tech College", "college");
		EducationalInstitution missingCoords = new EducationalInstitution(3L, null, null, "City School", "school");
		when(institutionRepository.findFiltered(null, null)).thenReturn(List.of(school, college, missingCoords));

		InstitutionService.InstitutionQueryResult result = institutionService.getInstitutions(null, null);

		assertThat(result.items()).hasSize(3);
		assertThat(result.meta())
				.containsEntry("total", 3)
				.containsEntry("withCoordinates", 2L)
				.containsEntry("withoutCoordinates", 1L)
				.containsEntry("countsByType", Map.of("college", 1L, "school", 2L))
				.containsKey("dataNote");
	}

	@Test
	void getInstitutionsNormalizesAreaAndType() {
		when(areaBoundaryRepository.findCanonicalAreaName("kommadi")).thenReturn(Optional.of("Kommadi"));
		when(institutionRepository.findFiltered("Kommadi", "college")).thenReturn(List.of());

		InstitutionService.InstitutionQueryResult result = institutionService.getInstitutions("kommadi", "College");

		assertThat(result.items()).isEmpty();
		assertThat(result.meta())
				.containsEntry("area", "Kommadi")
				.containsEntry("type", "college");
		verify(institutionRepository).findFiltered("Kommadi", "college");
	}

	@Test
	void getInstitutionsRejectsUnsupportedType() {
		assertThatThrownBy(() -> institutionService.getInstitutions(null, "hospital"))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("college, school, university");
	}

	@Test
	void getInstitutionsRejectsUnknownArea() {
		when(areaBoundaryRepository.findCanonicalAreaName("Gajuwaka")).thenReturn(Optional.empty());
		when(areaBoundaryRepository.findAllAreaNames()).thenReturn(List.of("Kommadi", "Madhurawada"));

		assertThatThrownBy(() -> institutionService.getInstitutions("Gajuwaka", null))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("Kommadi, Madhurawada");
	}
}
