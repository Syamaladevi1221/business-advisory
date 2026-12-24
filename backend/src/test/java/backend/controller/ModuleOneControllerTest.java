package backend.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.dto.InstitutionDto;
import backend.dto.RestaurantDto;
import backend.exception.InvalidRequestException;
import backend.service.InstitutionService;
import backend.service.RestaurantService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({RestaurantController.class, InstitutionController.class})
class ModuleOneControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RestaurantService restaurantService;

	@MockitoBean
	private InstitutionService institutionService;

	@Test
	void getRestaurantsReturnsOkWithEnvelope() throws Exception {
		RestaurantDto dto = new RestaurantDto(
				10L, "Harbor Cafe", "Visakhapatnam", "Cafe", new BigDecimal("4.2"),
				"Medium", "Madhurawada", null, "Yes", "dataset",
				"250 for two", "25 mins", null, "Madhurawada", 17.81, 83.35, true
		);
		when(restaurantService.getRestaurants("Madhurawada", null, null))
				.thenReturn(new RestaurantService.RestaurantQueryResult(
						List.of(dto),
						Map.of("total", 1, "area", "Madhurawada")
				));

		mockMvc.perform(get("/api/restaurants").param("area", "Madhurawada"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].businessName").value("Harbor Cafe"))
				.andExpect(jsonPath("$.data[0].hasCoordinates").value(true))
				.andExpect(jsonPath("$.meta.area").value("Madhurawada"));
	}

	@Test
	void getRestaurantsWithInvalidAreaReturnsBadRequest() throws Exception {
		when(restaurantService.getRestaurants("Unknown", null, null))
				.thenThrow(new InvalidRequestException("Unknown area 'Unknown'. Supported areas: Kommadi, Madhurawada"));

		mockMvc.perform(get("/api/restaurants").param("area", "Unknown"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Unknown area 'Unknown'. Supported areas: Kommadi, Madhurawada"));
	}

	@Test
	void getInstitutionsReturnsOkWithCounts() throws Exception {
		InstitutionDto dto = new InstitutionDto(5L, "Kommadi High School", "school", 17.83, 83.34, true);
		when(institutionService.getInstitutions("Kommadi", "school"))
				.thenReturn(new InstitutionService.InstitutionQueryResult(
						List.of(dto),
						Map.of("total", 1, "area", "Kommadi", "type", "school")
				));

		mockMvc.perform(get("/api/institutions").param("area", "Kommadi").param("type", "school"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data[0].institutionType").value("school"))
				.andExpect(jsonPath("$.meta.total").value(1));
	}

	@Test
	void databaseErrorReturnsSafeServiceUnavailableMessage() throws Exception {
		when(restaurantService.getRestaurants(null, null, null))
				.thenThrow(new DataAccessResourceFailureException("jdbc:postgresql://secret-details"));

		mockMvc.perform(get("/api/restaurants"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.message").value("Database service is temporarily unavailable."));
	}
}
