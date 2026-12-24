package backend.service;

import backend.config.LocationScoringProperties;
import backend.dto.LocationMapDto;
import backend.dto.LocationMapDto.AreaBoundaryDto;
import backend.dto.LocationRecommendationDto;
import backend.exception.InvalidRequestException;
import backend.repository.LocationAnalysisRepository;
import backend.repository.LocationAnalysisRepository.CandidateAnalysisRow;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LocationRecommendationService {

	public static final String SCORE_TYPE = "PRELIMINARY_HEURISTIC";
	public static final String SCORE_DISCLAIMER =
			"This suitability score is a preliminary weighted heuristic computed from existing PostGIS counts in public.location_analysis, not a validated prediction of actual business success.";
	private static final int DEFAULT_TOP_LIMIT = 10;
	private static final int MAX_TOP_LIMIT = 50;

	private final LocationAnalysisRepository locationAnalysisRepository;
	private final AreaValidationService areaValidationService;
	private final LocationScoringProperties scoringProperties;

	public LocationRecommendationService(
			LocationAnalysisRepository locationAnalysisRepository,
			AreaValidationService areaValidationService,
			LocationScoringProperties scoringProperties
	) {
		this.locationAnalysisRepository = locationAnalysisRepository;
		this.areaValidationService = areaValidationService;
		this.scoringProperties = scoringProperties;
	}

	public LocationQueryResult recommendTopLocations(String area, Integer limit) {
		String canonicalArea = areaValidationService.resolveRequiredArea(area);
		int effectiveLimit = limit == null ? DEFAULT_TOP_LIMIT : limit;
		if (effectiveLimit < 1 || effectiveLimit > MAX_TOP_LIMIT) {
			throw new InvalidRequestException("limit must be between 1 and " + MAX_TOP_LIMIT + ".");
		}

		List<ScoredCandidate> allScored = scoreAllCandidates();
		List<LocationRecommendationDto> ranked = rankFiltered(allScored, canonicalArea).stream()
				.limit(effectiveLimit)
				.toList();

		Map<String, Object> meta = baseMeta();
		meta.put("area", canonicalArea);
		meta.put("limit", effectiveLimit);
		meta.put("returnedCount", ranked.size());
		meta.put("totalCandidatesInArea", allScored.stream()
				.filter(c -> canonicalArea.equalsIgnoreCase(c.row().areaName()))
				.count());
		meta.put("totalCandidatesInDataset", allScored.size());

		return new LocationQueryResult(ranked, meta);
	}

	public LocationMapResult getMapData(String area) {
		String canonicalArea = areaValidationService.resolveOptionalArea(area);
		List<ScoredCandidate> allScored = scoreAllCandidates();
		List<LocationRecommendationDto> candidates = rankFiltered(allScored, canonicalArea);
		List<AreaBoundaryDto> boundaries = locationAnalysisRepository.findAreaBoundaries(canonicalArea);

		LocationMapDto mapDto = new LocationMapDto(candidates, boundaries, SCORE_TYPE, SCORE_DISCLAIMER);

		Map<String, Object> meta = baseMeta();
		meta.put("candidateCount", candidates.size());
		meta.put("boundaryCount", boundaries.size());
		if (canonicalArea != null) {
			meta.put("area", canonicalArea);
		}
		return new LocationMapResult(mapDto, meta);
	}

	private List<ScoredCandidate> scoreAllCandidates() {
		List<CandidateAnalysisRow> rows = locationAnalysisRepository.findAllCandidateAnalyses();
		if (rows.isEmpty()) {
			return List.of();
		}

		List<RawScoredRow> rawRows = new ArrayList<>(rows.size());
		double minRaw = Double.POSITIVE_INFINITY;
		double maxRaw = Double.NEGATIVE_INFINITY;

		for (CandidateAnalysisRow row : rows) {
			Map<String, Double> breakdown = computeBreakdown(row);
			double raw = breakdown.values().stream().mapToDouble(Double::doubleValue).sum();
			minRaw = Math.min(minRaw, raw);
			maxRaw = Math.max(maxRaw, raw);
			rawRows.add(new RawScoredRow(row, raw, breakdown));
		}

		double span = maxRaw - minRaw;
		List<ScoredCandidate> scored = new ArrayList<>(rawRows.size());
		for (RawScoredRow item : rawRows) {
			double normalized = span == 0.0 ? 50.0 : ((item.rawScore() - minRaw) / span) * 100.0;
			scored.add(new ScoredCandidate(item.row(), round2(item.rawScore()), round2(normalized), item.breakdown()));
		}
		return scored;
	}

	private List<LocationRecommendationDto> rankFiltered(List<ScoredCandidate> allScored, String canonicalArea) {
		List<ScoredCandidate> sorted = allScored.stream()
				.filter(c -> canonicalArea == null || canonicalArea.equalsIgnoreCase(c.row().areaName()))
				.sorted(Comparator.comparingDouble(ScoredCandidate::rawScore).reversed()
						.thenComparingLong(c -> c.row().candidateId()))
				.toList();

		List<LocationRecommendationDto> result = new ArrayList<>(sorted.size());
		for (int i = 0; i < sorted.size(); i++) {
			ScoredCandidate c = sorted.get(i);
			CandidateAnalysisRow r = c.row();
			result.add(new LocationRecommendationDto(
					i + 1,
					r.candidateId(),
					r.areaName(),
					r.latitude(),
					r.longitude(),
					r.restaurants500m(),
					r.restaurants1km(),
					r.restaurants2km(),
					r.schools500m(),
					r.schools1km(),
					r.schools2km(),
					r.colleges500m(),
					r.colleges1km(),
					r.colleges2km(),
					r.universities500m(),
					r.universities1km(),
					r.universities2km(),
					c.rawScore(),
					c.normalizedScore(),
					c.breakdown(),
					SCORE_TYPE,
					SCORE_DISCLAIMER
			));
		}
		return result;
	}

	private Map<String, Double> computeBreakdown(CandidateAnalysisRow row) {
		Map<String, Double> breakdown = new LinkedHashMap<>();
		breakdown.put("schools500m", round2(row.schools500m() * scoringProperties.getSchools500m()));
		breakdown.put("schools1km", round2(row.schools1km() * scoringProperties.getSchools1km()));
		breakdown.put("schools2km", round2(row.schools2km() * scoringProperties.getSchools2km()));
		breakdown.put("colleges500m", round2(row.colleges500m() * scoringProperties.getColleges500m()));
		breakdown.put("colleges1km", round2(row.colleges1km() * scoringProperties.getColleges1km()));
		breakdown.put("colleges2km", round2(row.colleges2km() * scoringProperties.getColleges2km()));
		breakdown.put("universities500m", round2(row.universities500m() * scoringProperties.getUniversities500m()));
		breakdown.put("universities1km", round2(row.universities1km() * scoringProperties.getUniversities1km()));
		breakdown.put("universities2km", round2(row.universities2km() * scoringProperties.getUniversities2km()));
		breakdown.put("restaurants500m", round2(row.restaurants500m() * scoringProperties.getRestaurants500m()));
		breakdown.put("restaurants1km", round2(row.restaurants1km() * scoringProperties.getRestaurants1km()));
		breakdown.put("restaurants2km", round2(row.restaurants2km() * scoringProperties.getRestaurants2km()));
		return breakdown;
	}

	private Map<String, Object> baseMeta() {
		Map<String, Object> meta = new LinkedHashMap<>();
		meta.put("scoreType", SCORE_TYPE);
		meta.put("scoreDisclaimer", SCORE_DISCLAIMER);
		meta.put("normalization", "min-max scaled 0-100 across all candidates in public.location_analysis");
		meta.put("weightsUsed", scoringProperties.asWeightMap());
		meta.put("sourceTables", List.of("public.candidate_locations", "public.location_analysis", "public.area_boundaries"));
		meta.put("dataNote", "No suitability_score column or custom view exists in the database; this heuristic is calculated transparently from existing PostGIS counts. Institution counts are not guaranteed to be unique campuses.");
		return meta;
	}

	private static double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	private record RawScoredRow(CandidateAnalysisRow row, double rawScore, Map<String, Double> breakdown) {
	}

	private record ScoredCandidate(
			CandidateAnalysisRow row,
			double rawScore,
			double normalizedScore,
			Map<String, Double> breakdown
	) {
	}

	public record LocationQueryResult(List<LocationRecommendationDto> items, Map<String, Object> meta) {
	}

	public record LocationMapResult(LocationMapDto mapData, Map<String, Object> meta) {
	}
}
