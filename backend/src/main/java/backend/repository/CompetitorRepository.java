package backend.repository;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class CompetitorRepository {

	private final JdbcClient jdbcClient;

	public CompetitorRepository(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	public List<NearbyCompetitorRow> findNearbyCompetitors(double latitude, double longitude, double maxRadiusMeters) {
		return jdbcClient.sql("""
				WITH query_point AS (
					SELECT ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography AS geog
				)
				SELECT
					rc.restaurant AS name,
					rc.address AS address,
					rc.latitude AS latitude,
					rc.longitude AS longitude,
					ST_Distance(
						ST_SetSRID(ST_MakePoint(rc.longitude, rc.latitude), 4326)::geography,
						qp.geog
					) AS distance_meters,
					r.business_id AS business_id,
					r.rating AS rating,
					r.food_type AS food_type,
					r.average_price AS average_price,
					r.budget AS budget,
					r.vegetarian AS vegetarian
				FROM public.restaurant_coordinates rc
				CROSS JOIN query_point qp
				LEFT JOIN LATERAL (
					SELECT
						res.business_id,
						res.rating,
						res.food_type,
						res.average_price,
						res.budget,
						res.vegetarian
					FROM public.restaurants res
					WHERE LOWER(TRIM(res.business_name)) = LOWER(TRIM(rc.restaurant))
					ORDER BY res.rating DESC NULLS LAST, res.business_id ASC
					LIMIT 1
				) r ON TRUE
				WHERE rc.latitude IS NOT NULL
				  AND rc.longitude IS NOT NULL
				  AND ST_DWithin(
					  ST_SetSRID(ST_MakePoint(rc.longitude, rc.latitude), 4326)::geography,
					  qp.geog,
					  :maxRadiusMeters
				  )
				ORDER BY distance_meters ASC, rc.restaurant ASC
				""")
				.param("latitude", latitude)
				.param("longitude", longitude)
				.param("maxRadiusMeters", maxRadiusMeters)
				.query((rs, rowNum) -> new NearbyCompetitorRow(
						rs.getString("name"),
						rs.getString("address"),
						rs.getDouble("latitude"),
						rs.getDouble("longitude"),
						rs.getDouble("distance_meters"),
						rs.getObject("business_id", Long.class),
						rs.getBigDecimal("rating"),
						rs.getString("food_type"),
						rs.getString("average_price"),
						rs.getString("budget"),
						rs.getString("vegetarian")
				))
				.list();
	}

	public record NearbyCompetitorRow(
			String name,
			String address,
			double latitude,
			double longitude,
			double distanceMeters,
			Long businessId,
			BigDecimal rating,
			String foodType,
			String averagePrice,
			String budget,
			String vegetarian
	) {
	}
}
