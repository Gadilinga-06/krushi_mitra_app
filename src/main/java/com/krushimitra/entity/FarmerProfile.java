package com.krushimitra.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Farmer profile details linked to a user account within a tenant.
 */
@Entity
@Table(name = "farmer_profiles")
public class FarmerProfile extends TenantAwareEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, unique = true)
	private User user;

	@Column(name = "village", length = 120)
	private String village;

	@Column(name = "taluk", length = 120)
	private String taluk;

	@Column(name = "district", length = 120)
	private String district;

	@Column(name = "state", nullable = false, length = 80)
	private String state = "Karnataka";

	@Column(name = "pincode", length = 12)
	private String pincode;

	@Column(name = "total_land_acres", precision = 10, scale = 2)
	private BigDecimal totalLandAcres = BigDecimal.ZERO;

	@Column(name = "landholding_category", length = 40)
	private String landholdingCategory;

	@Column(name = "ownership_status", length = 40)
	private String ownershipStatus;

	@Column(name = "primary_farming_activity", length = 60)
	private String primaryFarmingActivity;

	@Column(name = "primary_crops", length = 300)
	private String primaryCrops;

	@Column(name = "social_category", length = 30)
	private String socialCategory;

	@Column(name = "annual_income_range", length = 40)
	private String annualIncomeRange;

	@Column(name = "farming_experience_years")
	private Integer farmingExperienceYears = 0;

	@Column(name = "primary_soil_type", length = 80)
	private String primarySoilType;

	@Column(name = "irrigation_access", nullable = false)
	private boolean irrigationAccess = false;

	@Column(name = "irrigation_available_explicit")
	private Boolean irrigationAvailableExplicit;

	@Column(name = "has_bank_account")
	private Boolean hasBankAccount;

	@Column(name = "has_aadhaar")
	private Boolean hasAadhaar;

	@Column(name = "has_fruits_id")
	private Boolean hasFruitsId;

	@Column(name = "kyc_verified", nullable = false)
	private boolean kycVerified = false;

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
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

	public String getPincode() {
		return pincode;
	}

	public void setPincode(String pincode) {
		this.pincode = pincode;
	}

	public BigDecimal getTotalLandAcres() {
		return totalLandAcres;
	}

	public void setTotalLandAcres(BigDecimal totalLandAcres) {
		this.totalLandAcres = totalLandAcres;
	}

	public Integer getFarmingExperienceYears() {
		return farmingExperienceYears;
	}

	public void setFarmingExperienceYears(Integer farmingExperienceYears) {
		this.farmingExperienceYears = farmingExperienceYears;
	}

	public String getPrimarySoilType() {
		return primarySoilType;
	}

	public void setPrimarySoilType(String primarySoilType) {
		this.primarySoilType = primarySoilType;
	}

	public boolean isIrrigationAccess() {
		return irrigationAccess;
	}

	public void setIrrigationAccess(boolean irrigationAccess) {
		this.irrigationAccess = irrigationAccess;
	}

	public boolean isKycVerified() {
		return kycVerified;
	}

	public void setKycVerified(boolean kycVerified) {
		this.kycVerified = kycVerified;
	}

	public String getLandholdingCategory() { return landholdingCategory; }
	public void setLandholdingCategory(String landholdingCategory) { this.landholdingCategory = landholdingCategory; }
	public String getOwnershipStatus() { return ownershipStatus; }
	public void setOwnershipStatus(String ownershipStatus) { this.ownershipStatus = ownershipStatus; }
	public String getPrimaryFarmingActivity() { return primaryFarmingActivity; }
	public void setPrimaryFarmingActivity(String primaryFarmingActivity) { this.primaryFarmingActivity = primaryFarmingActivity; }
	public String getPrimaryCrops() { return primaryCrops; }
	public void setPrimaryCrops(String primaryCrops) { this.primaryCrops = primaryCrops; }
	public String getSocialCategory() { return socialCategory; }
	public void setSocialCategory(String socialCategory) { this.socialCategory = socialCategory; }
	public String getAnnualIncomeRange() { return annualIncomeRange; }
	public void setAnnualIncomeRange(String annualIncomeRange) { this.annualIncomeRange = annualIncomeRange; }
	public Boolean getIrrigationAvailableExplicit() { return irrigationAvailableExplicit; }
	public void setIrrigationAvailableExplicit(Boolean irrigationAvailableExplicit) { this.irrigationAvailableExplicit = irrigationAvailableExplicit; }
	public Boolean getHasBankAccount() { return hasBankAccount; }
	public void setHasBankAccount(Boolean hasBankAccount) { this.hasBankAccount = hasBankAccount; }
	public Boolean getHasAadhaar() { return hasAadhaar; }
	public void setHasAadhaar(Boolean hasAadhaar) { this.hasAadhaar = hasAadhaar; }
	public Boolean getHasFruitsId() { return hasFruitsId; }
	public void setHasFruitsId(Boolean hasFruitsId) { this.hasFruitsId = hasFruitsId; }
}
