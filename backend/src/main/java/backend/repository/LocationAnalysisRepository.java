package backend.repository;

import backend.dto.LocationMapDto.AreaBoundaryDto;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class LocationAnalysisRepository {

	private final JdbcClient jdbcClient;

	public LocationAnalysisRepository(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	public List<CandidateAnalysisRow> findAllCandidateAnalyses() {
		return jdbcClient.sql("""
				SELECT
					cl.candidate_id,
					COALESCE(la.area_name, cl.area_name) AS area_name,
					ST_Y(cl.location) AS latitude,
					ST_X(cl.location) AS longitude,
					COALESCE(la.restaurants_500m, 0) AS restaurants_500m,
					COALESCE(la.restaurants_1km, 0) AS restaurants_1km,
					COALESCE(la.restaurants_2km, 0) AS restaurants_2km,
					COALESCE(la.schools_500m, 0) AS schools_500m,
					COALESCE(la.schools_1km, 0) AS schools_1km,
					COALESCE(la.schools_2km, 0) AS schools_2km,
					COALESCE(la.colleges_500m, 0) AS colleges_500m,
					COALESCE(la.colleges_1km, 0) AS colleges_1km,
					COALESCE(la.colleges_2km, 0) AS colleges_2km,
					COALESCE(la.universities_500m, 0) AS universities_500m,
					COALESCE(la.universities_1km, 0) AS universities_1km,
					COALESCE(la.universities_2km, 0) AS universities_2km
				FROM public.candidate_locations cl
				INNER JOIN public.location_analysis la
					ON la.candidate_id = cl.candidate_id
				WHERE cl.location IS NOT NULL
				ORDER BY cl.candidate_id
				""")
				.query((rs, rowNum) -> new CandidateAnalysisRow(
						rs.getLong("candidate_id"),
						rs.getString("area_name"),
						rs.getDouble("latitude"),
						rs.getDouble("longitude"),
						rs.getInt("restaurants_500m"),
						rs.getInt("restaurants_1km"),
						rs.getInt("restaurants_2km"),
						rs.getInt("schools_500m"),
						rs.getInt("schools_1km"),
						rs.getInt("schools_2km"),
						rs.getInt("colleges_500m"),
						rs.getInt("colleges_1km"),
						rs.getInt("colleges_2km"),
						rs.getInt("universities_500m"),
						rs.getInt("universities_1km"),
						rs.getInt("universities_2km")
				))
				.list();
	}

	public List<AreaBoundaryDto> findAreaBoundaries(String canonicalArea) {
		if (canonicalArea == null) {
			return jdbcClient.sql("""
					SELECT area_id, area_name, ST_AsGeoJSON(boundary) AS geo_json
					FROM public.area_boundaries
					ORDER BY area_name
					""")
					.query((rs, rowNum) -> new AreaBoundaryDto(
							rs.getLong("area_id"),
							rs.getString("area_name"),
							rs.getString("geo_json")
					))
					.list();
		}
		return jdbcClient.sql("""
				SELECT area_id, area_name, ST_AsGeoJSON(boundary) AS geo_json
				FROM public.area_boundaries
				WHERE LOWER(area_name) = LOWER(:areaName)
				ORDER BY area_name
				""")
				.param("areaName", canonicalArea)
				.query((rs, rowNum) -> new AreaBoundaryDto(
						rs.getLong("area_id"),
						rs.getString("area_name"),
						rs.getString("geo_json")
				))
				.list();
	}

	public record CandidateAnalysisRow(
			Long candidateId,
			String areaName,
			double latitude,
			double longitude,
			int restaurants500m,
			int restaurants1km,
			int restaurants2km,
			int schools500m,
			int schools1km,
			int schools2km,
			int colleges500m,
			int colleges1km,
			int colleges2km,
			int universities500m,
			int universities1km,
			int universities2km
	) {
	}
}
