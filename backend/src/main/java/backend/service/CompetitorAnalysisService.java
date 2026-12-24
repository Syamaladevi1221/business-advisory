package backend.service;

import backend.dto.CompetitorAnalysisDto;
import backend.dto.CompetitorAnalysisDto.NearbyCompetitorDto;
import backend.dto.CompetitorAnalysisDto.PriceSummary;
import backend.dto.CompetitorAnalysisDto.RatingSummary;
import backend.exception.InvalidRequestException;
import backend.repository.CompetitorRepository;
import backend.repository.CompetitorRepository.NearbyCompetitorRow;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CompetitorAnalysisService {

	private static final double RADIUS_500M = 500.0;
	private static final double RADIUS_1KM = 1000.0;
	private static final double RADIUS_2KM = 2000.0;
	private static final double MIN_QUERY_RADIUS = 100.0;
	private static final double MAX_QUERY_RADIUS = 10000.0;
	private static final Pattern FIRST_NUMBER_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)");

	private final CompetitorRepository competitorRepository;

	public CompetitorAnalysisService(CompetitorRepository competitorRepository) {
		this.competitorRepository = competitorRepository;
	}

	public CompetitorAnalysisResult analyzeCompetitors(double latitude, double longitude, Double radiusMeters) {
		validateCoordinates(latitude, longitude);
		double effectiveListRadius = radiusMeters == null ? RADIUS_2KM : radiusMeters;
		if (!Double.isFinite(effectiveListRadius) || effectiveListRadius < MIN_QUERY_RADIUS || effectiveListRadius > MAX_QUERY_RADIUS) {
			throw new InvalidRequestException("radiusMeters must be between 100 and 10000.");
		}

		double queryRadius = Math.max(effectiveListRadius, RADIUS_2KM);
		List<NearbyCompetitorRow> rows = competitorRepository.findNearbyCompetitors(latitude, longitude, queryRadius);

		int count500m = 0;
		int count1km = 0;
		int count2km = 0;
		int matchedCount = 0;

		List<NearbyCompetitorDto> nearbyDtos = new ArrayList<>();
		List<Double> ratings = new ArrayList<>();
		List<Double> parsedPrices = new ArrayList<>();
		Set<String> rawPriceSamples = new LinkedHashSet<>();
		Map<String, Long> foodTypeCounts = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

		for (NearbyCompetitorRow row : rows) {
			double dist = row.distanceMeters();
			if (dist <= RADIUS_500M) {
				count500m++;
			}
			if (dist <= RADIUS_1KM) {
				count1km++;
			}
			if (dist <= RADIUS_2KM) {
				count2km++;
			}
			if (dist <= effectiveListRadius) {
				boolean matched = row.businessId() != null;
				if (matched) {
					matchedCount++;
				}
				nearbyDtos.add(new NearbyCompetitorDto(
						row.name(),
						row.address(),
						row.latitude(),
						row.longitude(),
						round2(dist),
						matched,
						row.businessId(),
						row.rating(),
						row.foodType(),
						row.averagePrice(),
						row.budget(),
						row.vegetarian()
				));

				if (row.rating() != null) {
					ratings.add(row.rating().doubleValue());
				}
				if (row.foodType() != null && !row.foodType().isBlank()) {
					for (String part : row.foodType().split(",")) {
						String token = part.trim();
						if (!token.isEmpty()) {
							foodTypeCounts.merge(token, 1L, Long::sum);
						}
					}
				}
				if (row.averagePrice() != null && !row.averagePrice().isBlank()) {
					String raw = row.averagePrice().trim();
					if (rawPriceSamples.size() < 10) {
						rawPriceSamples.add(raw);
					}
					parseFirstPositiveNumber(raw).ifPresent(parsedPrices::add);
				}
			}
		}

		DensityAssessment density = classifyDensity(count1km);
		RatingSummary ratingSummary = summarizeNumbers(ratings);
		PriceSummary priceSummary = summarizePrices(parsedPrices, List.copyOf(rawPriceSamples));

		CompetitorAnalysisDto dto = new CompetitorAnalysisDto(
				latitude,
				longitude,
				count500m,
				count1km,
				count2km,
				density.level(),
				density.explanation(),
				ratingSummary,
				priceSummary,
				foodTypeCounts,
				nearbyDtos,
				matchedCount,
				nearbyDtos.size() - matchedCount
		);

		Map<String, Object> meta = new LinkedHashMap<>();
		meta.put("listRadiusMeters", effectiveListRadius);
		meta.put("distanceMethod", "PostGIS ST_DWithin / ST_Distance on geography (SRID 4326)");
		meta.put("coordinateSource", "public.restaurant_coordinates");
		meta.put("attributeEnrichment", "case-insensitive exact name join against public.restaurants (best rating when duplicated)");
		meta.put("dataNote", "Unmatched coordinate rows reflect restaurants present in restaurant_coordinates without an exact name match in public.restaurants.");

		return new CompetitorAnalysisResult(dto, meta);
	}

	private void validateCoordinates(double latitude, double longitude) {
		if (!Double.isFinite(latitude) || latitude < -90.0 || latitude > 90.0) {
			throw new InvalidRequestException("latitude must be a finite number between -90 and 90.");
		}
		if (!Double.isFinite(longitude) || longitude < -180.0 || longitude > 180.0) {
			throw new InvalidRequestException("longitude must be a finite number between -180 and 180.");
		}
	}

	private DensityAssessment classifyDensity(int countWithin1km) {
		if (countWithin1km <= 3) {
			return new DensityAssessment("LOW", countWithin1km + " mapped competitor(s) within 1 km (threshold: 0-3).");
		}
		if (countWithin1km <= 10) {
			return new DensityAssessment("MODERATE", countWithin1km + " mapped competitors within 1 km (threshold: 4-10).");
		}
		if (countWithin1km <= 20) {
			return new DensityAssessment("HIGH", countWithin1km + " mapped competitors within 1 km (threshold: 11-20).");
		}
		return new DensityAssessment("VERY_HIGH", countWithin1km + " mapped competitors within 1 km (threshold: 21+).");
	}

	private RatingSummary summarizeNumbers(List<Double> ratings) {
		if (ratings.isEmpty()) {
			return new RatingSummary(null, null, null, 0);
		}
		double min = Double.POSITIVE_INFINITY;
		double max = Double.NEGATIVE_INFINITY;
		double sum = 0.0;
		for (double value : ratings) {
			min = Math.min(min, value);
			max = Math.max(max, value);
			sum += value;
		}
		return new RatingSummary(round2(sum / ratings.size()), round2(min), round2(max), ratings.size());
	}

	private PriceSummary summarizePrices(List<Double> prices, List<String> rawSamples) {
		String note = "average_price in public.restaurants is stored as free text (e.g., '100 for one'). Parsed values extract the first numeric figure only and may mix per-one and per-two phrasing.";
		if (prices.isEmpty()) {
			return new PriceSummary(null, null, null, 0, rawSamples, note);
		}
		double min = Double.POSITIVE_INFINITY;
		double max = Double.NEGATIVE_INFINITY;
		double sum = 0.0;
		for (double value : prices) {
			min = Math.min(min, value);
			max = Math.max(max, value);
			sum += value;
		}
		return new PriceSummary(round2(sum / prices.size()), round2(min), round2(max), prices.size(), rawSamples, note);
	}

	private java.util.Optional<Double> parseFirstPositiveNumber(String text) {
		Matcher matcher = FIRST_NUMBER_PATTERN.matcher(text.replace(",", ""));
		if (!matcher.find()) {
			return java.util.Optional.empty();
		}
		try {
			double value = Double.parseDouble(matcher.group(1));
			return value > 0 ? java.util.Optional.of(value) : java.util.Optional.empty();
		} catch (NumberFormatException ex) {
			return java.util.Optional.empty();
		}
	}

	private static double round2(double value) {
		return Math.round(value * 100.0) / 100.0;
	}

	private record DensityAssessment(String level, String explanation) {
	}

	public record CompetitorAnalysisResult(CompetitorAnalysisDto analysis, Map<String, Object> meta) {
	}
}
