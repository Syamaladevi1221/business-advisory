package backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import backend.config.LocationScoringProperties;
import backend.dto.LocationMapDto.AreaBoundaryDto;
import backend.exception.InvalidRequestException;
import backend.repository.AreaBoundaryRepository;
import backend.repository.LocationAnalysisRepository;
import backend.repository.LocationAnalysisRepository.CandidateAnalysisRow;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LocationRecommendationServiceTest {

	@Mock
	private LocationAnalysisRepository locationAnalysisRepository;

	@Mock
	private AreaBoundaryRepository areaBoundaryRepository;

	private LocationRecommendationService service;

	@BeforeEach
	void setUp() {
		AreaValidationService areaValidationService = new AreaValidationService(areaBoundaryRepository);
		service = new LocationRecommendationService(
				locationAnalysisRepository,
				areaValidationService,
				new LocationScoringProperties()
		);
	}

	@Test
	void ranksCandidatesWithPreliminaryHeuristicAndNormalizesScore() {
		when(areaBoundaryRepository.findCanonicalAreaName("kommadi")).thenReturn(Optional.of("Kommadi"));
		when(locationAnalysisRepository.findAllCandidateAnalyses()).thenReturn(List.of(
				new CandidateAnalysisRow(1L, "Kommadi", 17.83, 83.35, 1, 2, 3, 2, 3, 4, 2, 2, 3, 1, 1, 1),
				new CandidateAnalysisRow(2L, "Kommadi", 17.84, 83.36, 5, 8, 10, 0, 0, 1, 0, 0, 0, 0, 0, 0),
				new CandidateAnalysisRow(3L, "Madhurawada", 17.81, 83.35, 0, 1, 2, 1, 1, 2, 1, 1, 2, 0, 0, 1)
		));

		var result = service.recommendTopLocations("kommadi", 10);

		assertThat(result.items()).hasSize(2);
		assertThat(result.items().get(0).candidateId()).isEqualTo(1L);
		assertThat(result.items().get(0).rank()).isEqualTo(1);
		assertThat(result.items().get(0).suitabilityScore()).isEqualTo(100.0);
		assertThat(result.items().get(0).scoreType()).isEqualTo("PRELIMINARY_HEURISTIC");
		assertThat(result.items().get(1).candidateId()).isEqualTo(2L);
		assertThat(result.items().get(1).suitabilityScore()).isEqualTo(0.0);
		assertThat(result.meta())
				.containsEntry("area", "Kommadi")
				.containsEntry("totalCandidatesInArea", 2L)
				.containsEntry("totalCandidatesInDataset", 3);
	}

	@Test
	void returnsMapDataWithBoundaries() {
		when(locationAnalysisRepository.findAllCandidateAnalyses()).thenReturn(List.of(
				new CandidateAnalysisRow(1L, "Kommadi", 17.83, 83.35, 0, 1, 2, 1, 2, 3, 1, 1, 1, 0, 0, 0)
		));
		when(locationAnalysisRepository.findAreaBoundaries(null)).thenReturn(List.of(
				new AreaBoundaryDto(1L, "Kommadi", "{\"type\":\"MultiPolygon\",\"coordinates\":[]}")
		));

		var result = service.getMapData(null);

		assertThat(result.mapData().candidates()).hasSize(1);
		assertThat(result.mapData().areaBoundaries()).hasSize(1);
		assertThat(result.mapData().scoreType()).isEqualTo("PRELIMINARY_HEURISTIC");
	}

	@Test
	void rejectsOutOfRangeLimit() {
		when(areaBoundaryRepository.findCanonicalAreaName("Kommadi")).thenReturn(Optional.of("Kommadi"));

		assertThatThrownBy(() -> service.recommendTopLocations("Kommadi", 0))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("limit");
		assertThatThrownBy(() -> service.recommendTopLocations("Kommadi", 100))
				.isInstanceOf(InvalidRequestException.class)
				.hasMessageContaining("limit");
	}
}
