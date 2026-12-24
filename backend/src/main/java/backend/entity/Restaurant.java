package backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "restaurants", schema = "public")
public class Restaurant {

	@Id
	@Column(name = "business_id", nullable = false)
	private Long businessId;

	@Column(name = "business_name", nullable = false)
	private String businessName;

	@Column(name = "city")
	private String city;

	@Column(name = "food_type")
	private String foodType;

	@Column(name = "rating")
	private BigDecimal rating;

	@Column(name = "budget")
	private String budget;

	@Column(name = "address", columnDefinition = "text")
	private String address;

	@Column(name = "vegetarian")
	private String vegetarian;

	@Column(name = "source")
	private String source;

	@Column(name = "address_2")
	private String address2;

	@Column(name = "average_price")
	private String averagePrice;

	@Column(name = "average_delivery_time")
	private String averageDeliveryTime;

	@Column(name = "safety_measures")
	private String safetyMeasures;

	@Column(name = "locations")
	private String locations;

	@Column(name = "latitude")
	private Double latitude;

	@Column(name = "longitude")
	private Double longitude;

	protected Restaurant() {
	}

	public Restaurant(
			Long businessId,
			String businessName,
			String city,
			String foodType,
			BigDecimal rating,
			String budget,
			String address,
			String vegetarian,
			String source,
			String address2,
			String averagePrice,
			String averageDeliveryTime,
			String safetyMeasures,
			String locations,
			Double latitude,
			Double longitude
	) {
		this.businessId = businessId;
		this.businessName = businessName;
		this.city = city;
		this.foodType = foodType;
		this.rating = rating;
		this.budget = budget;
		this.address = address;
		this.vegetarian = vegetarian;
		this.source = source;
		this.address2 = address2;
		this.averagePrice = averagePrice;
		this.averageDeliveryTime = averageDeliveryTime;
		this.safetyMeasures = safetyMeasures;
		this.locations = locations;
		this.latitude = latitude;
		this.longitude = longitude;
	}

	public Long getBusinessId() {
		return businessId;
	}

	public String getBusinessName() {
		return businessName;
	}

	public String getCity() {
		return city;
	}

	public String getFoodType() {
		return foodType;
	}

	public BigDecimal getRating() {
		return rating;
	}

	public String getBudget() {
		return budget;
	}

	public String getAddress() {
		return address;
	}

	public String getVegetarian() {
		return vegetarian;
	}

	public String getSource() {
		return source;
	}

	public String getAddress2() {
		return address2;
	}

	public String getAveragePrice() {
		return averagePrice;
	}

	public String getAverageDeliveryTime() {
		return averageDeliveryTime;
	}

	public String getSafetyMeasures() {
		return safetyMeasures;
	}

	public String getLocations() {
		return locations;
	}

	public Double getLatitude() {
		return latitude;
	}

	public Double getLongitude() {
		return longitude;
	}
}
