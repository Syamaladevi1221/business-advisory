package backend.repository;

import backend.entity.Restaurant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

	@Query(value = """
			SELECT r.*
			FROM public.restaurants r
			WHERE (
				CAST(:area AS text) IS NULL
				OR COALESCE(r.locations, '') ILIKE '%' || CAST(:area AS text) || '%'
				OR COALESCE(r.address, '') ILIKE '%' || CAST(:area AS text) || '%'
				OR COALESCE(r.address_2, '') ILIKE '%' || CAST(:area AS text) || '%'
				OR (
					r.latitude IS NOT NULL
					AND r.longitude IS NOT NULL
					AND EXISTS (
						SELECT 1
						FROM public.area_boundaries ab
						WHERE LOWER(ab.area_name) = LOWER(CAST(:area AS text))
						  AND ST_Covers(
							  ab.boundary,
							  ST_SetSRID(ST_MakePoint(r.longitude, r.latitude), 4326)
						  )
					)
				)
			)
			AND (
				CAST(:foodType AS text) IS NULL
				OR COALESCE(r.food_type, '') ILIKE '%' || CAST(:foodType AS text) || '%'
			)
			AND (
				CAST(:search AS text) IS NULL
				OR r.business_name ILIKE '%' || CAST(:search AS text) || '%'
				OR COALESCE(r.food_type, '') ILIKE '%' || CAST(:search AS text) || '%'
			)
			ORDER BY r.business_id
			""", nativeQuery = true)
	List<Restaurant> findFiltered(
			@Param("area") String area,
			@Param("foodType") String foodType,
			@Param("search") String search
	);
}
