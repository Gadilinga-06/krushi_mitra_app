package com.krushimitra.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class FarmerEligibilityProfileRequest {

	@NotBlank(message = "State is required")
	@Size(max = 80)
	private String state = "Karnataka";

	@Size(max = 120)
	private String district;

	@Size(max = 120)
	private String village;

	@Size(max = 40)
	private String landholdingCategory;

	@DecimalMin(value = "0.0", message = "Farm area cannot be negative")
	private BigDecimal totalLandAcres;

	@Size(max = 40)
	private String ownershipStatus;

	@Size(max = 60)
	private String primaryFarmingActivity;

	@Size(max = 300)
	private String primaryCrops;

	@Size(max = 30)
	private String socialCategory;

	@Size(max = 40)
	private String annualIncomeRange;

	private Boolean irrigationAvailable;
	private Boolean hasBankAccount;
	private Boolean hasAadhaar;
	private Boolean hasFruitsId;

	public String getState() { return state; }
	public void setState(String state) { this.state = state; }
	public String getDistrict() { return district; }
	public void setDistrict(String district) { this.district = district; }
	public String getVillage() { return village; }
	public void setVillage(String village) { this.village = village; }
	public String getLandholdingCategory() { return landholdingCategory; }
	public void setLandholdingCategory(String landholdingCategory) { this.landholdingCategory = landholdingCategory; }
	public BigDecimal getTotalLandAcres() { return totalLandAcres; }
	public void setTotalLandAcres(BigDecimal totalLandAcres) { this.totalLandAcres = totalLandAcres; }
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
	public Boolean getIrrigationAvailable() { return irrigationAvailable; }
	public void setIrrigationAvailable(Boolean irrigationAvailable) { this.irrigationAvailable = irrigationAvailable; }
	public Boolean getHasBankAccount() { return hasBankAccount; }
	public void setHasBankAccount(Boolean hasBankAccount) { this.hasBankAccount = hasBankAccount; }
	public Boolean getHasAadhaar() { return hasAadhaar; }
	public void setHasAadhaar(Boolean hasAadhaar) { this.hasAadhaar = hasAadhaar; }
	public Boolean getHasFruitsId() { return hasFruitsId; }
	public void setHasFruitsId(Boolean hasFruitsId) { this.hasFruitsId = hasFruitsId; }
}
