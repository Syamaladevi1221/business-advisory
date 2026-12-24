package backend.service;

import backend.dto.CompetitorAnalysisDto;
import backend.dto.MarketGapDto;
import backend.dto.MarketGapDto.PotentialOpportunity;
import backend.dto.MarketGapRequest;
import backend.dto.ReviewAnalysisDto;
import backend.dto.ReviewAnalysisDto.ThemeCount;
import backend.entity.Restaurant;
import backend.exception.InvalidRequestException;
import backend.repository.RestaurantRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MarketGapDiscoveryService {

	public static final String DISCLAIMER =
			"Findings represent potential differentiation opportunities, not proven market gaps. Absence of a category in the dataset does not prove unmet customer demand.";
	private static final int MIN_CITY_CATEGORY_COUNT = 5;
	private static final int MAX_UNDERREPRESENTED_CATEGORIES = 8;

	private final RestaurantRepository restaurantRepository;
	private final CompetitorAnalysisService competitorAnalysisService;
	private final ReviewAnalysisService reviewAnalysisService;

	public MarketGapDiscoveryService(
			RestaurantRepository restaurantRepository,
			CompetitorAnalysisService competitorAnalysisService,
			ReviewAnalysisService reviewAnalysisService
	) {
		this.restaurantRepository = restaurantRepository;
		this.competitorAnalysisService = competitorAnalysisService;
		this.reviewAnalysisService = reviewAnalysisService;
	}

	public MarketGapDto discoverGaps(MarketGapRequest request) {
		if (request == null) {
			throw new InvalidRequestException("Market gap request body is required.");
		}
		boolean hasLat = request.latitude() != null;
		boolean hasLon = request.longitude() != null;
		if (hasLat != hasLon) {
			throw new InvalidRequestException("Both latitude and longitude must be provided together.");
		}

		ReviewAnalysisDto reviewInsights = reviewAnalysisService.analyzeReviews(request.reviews());
		boolean spatialUsed = hasLat && hasLon;

		Map<String, Long> nearbyFoodTypes = Map.of();
		List<String> underrepresented = List.of();
		List<PotentialOpportunity> opportunities = new ArrayList<>();

		if (reviewInsights.reviewDataAvailable()) {
			for (ThemeCount complaint : reviewInsights.commonComplaints()) {
				opportunities.add(new PotentialOpportunity(
						"Address " + humanize(complaint.theme()),
						"SERVICE_OR_QUALITY_GAP",
						"POTENTIAL_OPPORTUNITY",
						"CUSTOMER_REVIEWS",
						complaint.mentionCount() + " negative review(s) mentioned keywords: " + String.join(", ", complaint.matchedKeywords()) + ".",
						"Validate operational improvements and position your offering around solving this recurring pain point."
				));
			}
			for (ThemeCount preference : reviewInsights.recurringPreferences().stream().limit(3).toList()) {
				opportunities.add(new PotentialOpportunity(
						"Emphasize " + humanize(preference.theme()),
						"DIFFERENTIATION_ANGLE",
						"POTENTIAL_OPPORTUNITY",
						"CUSTOMER_REVIEWS",
						preference.mentionCount() + " positive review(s) highlighted: " + String.join(", ", preference.matchedKeywords()) + ".",
						"Test whether customers in your target location prioritize this attribute and price accordingly."
				));
			}
		}

		if (spatialUsed) {
			CompetitorAnalysisDto competitor = competitorAnalysisService
					.analyzeCompetitors(request.latitude(), request.longitude(), 2000.0)
					.analysis();
			nearbyFoodTypes = competitor.foodTypeDistribution();

			Set<String> nearbyLower = nearbyFoodTypes.keySet().stream()
					.map(k -> k.toLowerCase(Locale.ROOT))
					.collect(Collectors.toSet());

			Map<String, Long> cityFoodTypes = computeDatasetFoodTypes();
			List<String> missingFromNearby = cityFoodTypes.entrySet().stream()
					.filter(entry -> entry.getValue() >= MIN_CITY_CATEGORY_COUNT)
					.filter(entry -> !nearbyLower.contains(entry.getKey().toLowerCase(Locale.ROOT)))
					.sorted(Map.Entry.<String, Long>comparingByValue().reversed()
							.thenComparing(Map.Entry::getKey))
					.limit(MAX_UNDERREPRESENTED_CATEGORIES)
					.map(Map.Entry::getKey)
					.toList();

			underrepresented = missingFromNearby;

			if (!missingFromNearby.isEmpty()) {
				opportunities.add(new PotentialOpportunity(
						"Underrepresented food categories within 2km",
						"CATEGORY_GAP",
						"POTENTIAL_OPPORTUNITY",
						"DATASET_COMPARISON_NOT_PROVEN_DEMAND",
						"These categories appear " + MIN_CITY_CATEGORY_COUNT + "+ times in public.restaurants across the wider city dataset but were not matched among mapped competitors within 2km: "
								+ String.join(", ", missingFromNearby) + ".",
						"Verify on the ground whether these outlets exist without map coordinates and test local customer demand before choosing a cuisine."
				));
			}
		}

		String status;
		if (!spatialUsed && !reviewInsights.reviewDataAvailable()) {
			status = "LIMITED_DATA";
		} else if (spatialUsed && reviewInsights.reviewDataAvailable()) {
			status = "COMBINED_ANALYSIS";
		} else if (spatialUsed) {
			status = "COMPETITOR_DATA_ONLY_NO_REVIEWS";
		} else {
			status = "REVIEW_DATA_ONLY_NO_LOCATION";
		}

		return new MarketGapDto(
				status,
				DISCLAIMER,
				reviewInsights.reviewDataAvailable(),
				spatialUsed,
				nearbyFoodTypes,
				underrepresented,
				opportunities,
				reviewInsights
		);
	}

	private Map<String, Long> computeDatasetFoodTypes() {
		List<Restaurant> restaurants = restaurantRepository.findAll();
		Map<String, Long> counts = new LinkedHashMap<>();
		for (Restaurant restaurant : restaurants) {
			String raw = restaurant.getFoodType();
			if (raw == null || raw.isBlank()) {
				continue;
			}
			for (String part : raw.split(",")) {
				String token = part.trim();
				if (!token.isEmpty()) {
					counts.merge(token, 1L, Long::sum);
				}
			}
		}
		return counts;
	}

	private String humanize(String enumLike) {
		return enumLike.toLowerCase(Locale.ROOT).replace('_', ' ');
	}
}
