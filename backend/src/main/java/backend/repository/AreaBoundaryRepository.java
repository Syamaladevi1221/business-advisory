package backend.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AreaBoundaryRepository {

	private final JdbcClient jdbcClient;

	public AreaBoundaryRepository(JdbcClient jdbcClient) {
		this.jdbcClient = jdbcClient;
	}

	public List<String> findAllAreaNames() {
		return jdbcClient.sql("""
				SELECT area_name
				FROM public.area_boundaries
				ORDER BY area_name
				""")
				.query(String.class)
				.list();
	}

	public Optional<String> findCanonicalAreaName(String areaName) {
		return jdbcClient.sql("""
				SELECT area_name
				FROM public.area_boundaries
				WHERE LOWER(area_name) = LOWER(:areaName)
				LIMIT 1
				""")
				.param("areaName", areaName)
				.query(String.class)
				.optional();
	}
}
