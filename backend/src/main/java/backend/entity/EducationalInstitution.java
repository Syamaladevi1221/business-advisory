package backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "educational_institutions", schema = "public")
public class EducationalInstitution {

	@Id
	@Column(name = "institution_id", nullable = false)
	private Long institutionId;

	@Column(name = "latitude")
	private Double latitude;

	@Column(name = "longitude")
	private Double longitude;

	@Column(name = "name")
	private String name;

	@Column(name = "institution_type")
	private String institutionType;

	protected EducationalInstitution() {
	}

	public EducationalInstitution(
			Long institutionId,
			Double latitude,
			Double longitude,
			String name,
			String institutionType
	) {
		this.institutionId = institutionId;
		this.latitude = latitude;
		this.longitude = longitude;
		this.name = name;
		this.institutionType = institutionType;
	}

	public Long getInstitutionId() {
		return institutionId;
	}

	public Double getLatitude() {
		return latitude;
	}

	public Double getLongitude() {
		return longitude;
	}

	public String getName() {
		return name;
	}

	public String getInstitutionType() {
		return institutionType;
	}
}
