package backend.controller;

import backend.dto.ApiResponse;
import backend.dto.RestaurantDto;
import backend.service.RestaurantService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

	private final RestaurantService restaurantService;

	public RestaurantController(RestaurantService restaurantService) {
		this.restaurantService = restaurantService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<RestaurantDto>>> getRestaurants(
			@RequestParam(required = false) String area,
			@RequestParam(required = false) String foodType,
			@RequestParam(required = false) String search
	) {
		RestaurantService.RestaurantQueryResult result = restaurantService.getRestaurants(area, foodType, search);
		return ResponseEntity.ok(ApiResponse.ok(result.items(), result.meta()));
	}
}
