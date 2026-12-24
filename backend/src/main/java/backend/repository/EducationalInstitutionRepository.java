package backend.repository;

import backend.entity.EducationalInstitution;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EducationalInstitutionRepository extends JpaRepository<EducationalInstitution, Long> {

	@Query(value = """
			SELECT ei.*
			FROM public.educational_institutions ei
			WHERE (
				CAST(:area AS text) IS NULL
				OR (
					ei.latitude IS NOT NULL
					AND ei.longitude IS NOT NULL
					AND EXISTS (
						SELECT 1
						FROM public.area_boundaries ab
						WHERE LOWER(ab.area_name) = LOWER(CAST(:area AS text))
						  AND ST_Covers(
							  ab.boundary,
							  ST_SetSRID(ST_MakePoint(ei.longitude, ei.latitude), 4326)
						  )
					)
				)
			)
			AND (
				CAST(:institutionType AS text) IS NULL
				OR LOWER(COALESCE(ei.institution_type, '')) = LOWER(CAST(:institutionType AS text))
			)
			ORDER BY ei.institution_id
			""", nativeQuery = true)
	List<EducationalInstitution> findFiltered(
			@Param("area") String area,
			@Param("institutionType") String institutionType
	);
}
