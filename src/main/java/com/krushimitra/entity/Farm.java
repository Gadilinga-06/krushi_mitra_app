package com.krushimitra.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "farms")
public class Farm extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@Column(name = "address_line", length = 255)
	private String addressLine;

	@Column(name = "village", length = 120)
	private String village;

	@Column(name = "taluk", length = 120)
	private String taluk;

	@Column(name = "district", nullable = false, length = 120)
	private String district;

	@Column(name = "state", nullable = false, length = 80)
	private String state = "Karnataka";

	@Column(name = "pincode", length = 12)
	private String pincode;

	@Column(name = "latitude", precision = 10, scale = 7)
	private BigDecimal latitude;

	@Column(name = "longitude", precision = 10, scale = 7)
	private BigDecimal longitude;

	@Column(name = "total_area_acres", nullable = false, precision = 10, scale = 2)
	private BigDecimal totalAreaAcres;

	@Column(name = "area_unit", nullable = false, length = 20)
	private String areaUnit = "ACRE";

	@Column(name = "soil_type", length = 80)
	private String soilType;

	@Column(name = "ownership_type", length = 40)
	private String ownershipType = "OWNED";

	@Column(name = "water_source", length = 80)
	private String waterSource;

	@Column(name = "archived", nullable = false)
	private boolean archived = false;

	public User getFarmer() {
		return farmer;
	}

	public void setFarmer(User farmer) {
		this.farmer = farmer;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getVillage() {
		return village;
	}

	public void setVillage(String village) {
		this.village = village;
	}

	public String getTaluk() {
		return taluk;
	}

	public void setTaluk(String taluk) {
		this.taluk = taluk;
	}

	public String getDistrict() {
		return district;
	}

	public void setDistrict(String district) {
		this.district = district;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public void setLatitude(BigDecimal latitude) {
		this.latitude = latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}

	public void setLongitude(BigDecimal longitude) {
		this.longitude = longitude;
	}

	public BigDecimal getTotalAreaAcres() {
		return totalAreaAcres;
	}

	public void setTotalAreaAcres(BigDecimal totalAreaAcres) {
		this.totalAreaAcres = totalAreaAcres;
	}

	public String getOwnershipType() {
		return ownershipType;
	}

	public void setOwnershipType(String ownershipType) {
		this.ownershipType = ownershipType;
	}

	public String getWaterSource() {
		return waterSource;
	}

	public void setWaterSource(String waterSource) {
		this.waterSource = waterSource;
	}

	public String getAddressLine() {
		return addressLine;
	}

	public void setAddressLine(String addressLine) {
		this.addressLine = addressLine;
	}

	public String getPincode() {
		return pincode;
	}

	public void setPincode(String pincode) {
		this.pincode = pincode;
	}

	public String getAreaUnit() {
		return areaUnit;
	}

	public void setAreaUnit(String areaUnit) {
		this.areaUnit = areaUnit;
	}

	public String getSoilType() {
		return soilType;
	}

	public void setSoilType(String soilType) {
		this.soilType = soilType;
	}

	public boolean isArchived() {
		return archived;
	}

	public void setArchived(boolean archived) {
		this.archived = archived;
	}
}
