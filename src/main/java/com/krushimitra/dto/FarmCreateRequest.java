package com.krushimitra.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class FarmCreateRequest {

	@NotBlank(message = "Farm name is required")
	@Size(max = 150)
	private String name;

	@Size(max = 255)
	private String addressLine;

	@Size(max = 120)
	private String village;

	@Size(max = 120)
	private String taluk;

	@NotBlank(message = "District is required")
	@Size(max = 120)
	private String district;

	@NotBlank(message = "State is required")
	@Size(max = 80)
	private String state = "Karnataka";

	@Pattern(regexp = "^(\\d{6})?$", message = "PIN code must be 6 digits")
	private String pincode;

	@DecimalMin(value = "-90.0", message = "Invalid latitude")
	@DecimalMax(value = "90.0", message = "Invalid latitude")
	private BigDecimal latitude;

	@DecimalMin(value = "-180.0", message = "Invalid longitude")
	@DecimalMax(value = "180.0", message = "Invalid longitude")
	private BigDecimal longitude;

	@NotNull(message = "Total area is required")
	@DecimalMin(value = "0.01", message = "Area must be greater than 0")
	private BigDecimal totalAreaAcres;

	@NotBlank
	private String areaUnit = "ACRE";

	private String ownershipType = "OWNED";

	@Size(max = 80)
	private String waterSource;

	@NotBlank(message = "Field name is required")
	@Size(max = 120)
	private String initialFieldName = "Main Field";

	@NotBlank(message = "Soil type is required")
	@Size(max = 80)
	private String soilType = "Red Loam";

	@Size(max = 80)
	private String irrigationType = "Rainfed";

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getVillage() { return village; }
	public void setVillage(String village) { this.village = village; }
	public String getTaluk() { return taluk; }
	public void setTaluk(String taluk) { this.taluk = taluk; }
	public String getDistrict() { return district; }
	public void setDistrict(String district) { this.district = district; }
	public String getState() { return state; }
	public void setState(String state) { this.state = state; }
	public BigDecimal getTotalAreaAcres() { return totalAreaAcres; }
	public void setTotalAreaAcres(BigDecimal totalAreaAcres) { this.totalAreaAcres = totalAreaAcres; }
	public String getOwnershipType() { return ownershipType; }
	public void setOwnershipType(String ownershipType) { this.ownershipType = ownershipType; }
	public String getWaterSource() { return waterSource; }
	public void setWaterSource(String waterSource) { this.waterSource = waterSource; }
	public String getInitialFieldName() { return initialFieldName; }
	public void setInitialFieldName(String initialFieldName) { this.initialFieldName = initialFieldName; }
	public String getSoilType() { return soilType; }
	public void setSoilType(String soilType) { this.soilType = soilType; }
	public String getIrrigationType() { return irrigationType; }
	public void setIrrigationType(String irrigationType) { this.irrigationType = irrigationType; }
	public String getAddressLine() { return addressLine; }
	public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
	public String getPincode() { return pincode; }
	public void setPincode(String pincode) { this.pincode = pincode; }
	public BigDecimal getLatitude() { return latitude; }
	public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }
	public BigDecimal getLongitude() { return longitude; }
	public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }
	public String getAreaUnit() { return areaUnit; }
	public void setAreaUnit(String areaUnit) { this.areaUnit = areaUnit; }
}
