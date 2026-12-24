package backend.config;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.location-scoring")
public class LocationScoringProperties {

	private double schools500m = 1.5;
	private double schools1km = 0.8;
	private double schools2km = 0.3;
	private double colleges500m = 2.5;
	private double colleges1km = 1.5;
	private double colleges2km = 0.6;
	private double universities500m = 3.5;
	private double universities1km = 2.0;
	private double universities2km = 0.8;
	private double restaurants500m = -1.2;
	private double restaurants1km = -0.6;
	private double restaurants2km = -0.2;

	public double getSchools500m() {
		return schools500m;
	}

	public void setSchools500m(double schools500m) {
		this.schools500m = schools500m;
	}

	public double getSchools1km() {
		return schools1km;
	}

	public void setSchools1km(double schools1km) {
		this.schools1km = schools1km;
	}

	public double getSchools2km() {
		return schools2km;
	}

	public void setSchools2km(double schools2km) {
		this.schools2km = schools2km;
	}

	public double getColleges500m() {
		return colleges500m;
	}

	public void setColleges500m(double colleges500m) {
		this.colleges500m = colleges500m;
	}

	public double getColleges1km() {
		return colleges1km;
	}

	public void setColleges1km(double colleges1km) {
		this.colleges1km = colleges1km;
	}

	public double getColleges2km() {
		return colleges2km;
	}

	public void setColleges2km(double colleges2km) {
		this.colleges2km = colleges2km;
	}

	public double getUniversities500m() {
		return universities500m;
	}

	public void setUniversities500m(double universities500m) {
		this.universities500m = universities500m;
	}

	public double getUniversities1km() {
		return universities1km;
	}

	public void setUniversities1km(double universities1km) {
		this.universities1km = universities1km;
	}

	public double getUniversities2km() {
		return universities2km;
	}

	public void setUniversities2km(double universities2km) {
		this.universities2km = universities2km;
	}

	public double getRestaurants500m() {
		return restaurants500m;
	}

	public void setRestaurants500m(double restaurants500m) {
		this.restaurants500m = restaurants500m;
	}

	public double getRestaurants1km() {
		return restaurants1km;
	}

	public void setRestaurants1km(double restaurants1km) {
		this.restaurants1km = restaurants1km;
	}

	public double getRestaurants2km() {
		return restaurants2km;
	}

	public void setRestaurants2km(double restaurants2km) {
		this.restaurants2km = restaurants2km;
	}

	public Map<String, Double> asWeightMap() {
		Map<String, Double> weights = new LinkedHashMap<>();
		weights.put("schools500m", schools500m);
		weights.put("schools1km", schools1km);
		weights.put("schools2km", schools2km);
		weights.put("colleges500m", colleges500m);
		weights.put("colleges1km", colleges1km);
		weights.put("colleges2km", colleges2km);
		weights.put("universities500m", universities500m);
		weights.put("universities1km", universities1km);
		weights.put("universities2km", universities2km);
		weights.put("restaurants500m", restaurants500m);
		weights.put("restaurants1km", restaurants1km);
		weights.put("restaurants2km", restaurants2km);
		return weights;
	}
}
