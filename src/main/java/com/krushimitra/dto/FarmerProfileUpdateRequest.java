package com.krushimitra.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Editable farmer profile payload for MVC forms and REST API updates.
 */
public class FarmerProfileUpdateRequest {

	@NotBlank(message = "Full name is required")
	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	private String fullName;

	@Email(message = "Please enter a valid email address")
	@Size(max = 150)
	private String email;

	@Size(max = 16)
	private String preferredLanguage = "kn";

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

	@Pattern(regexp = "^(\\d{6})?$", message = "Pincode must be 6 digits")
	private String pincode;

	@DecimalMin(value = "0.0", message = "Total land area cannot be negative")
	private BigDecimal totalLandAcres;

	@Size(max = 40)
	private String landholdingCategory;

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

	@Min(value = 0, message = "Farming experience cannot be negative")
	@Max(value = 100, message = "Farming experience seems too large")
	private Integer farmingExperienceYears = 0;

	@Size(max = 80)
	private String primarySoilType;

	private boolean irrigationAccess;
	private Boolean hasBankAccount;
	private Boolean hasAadhaar;
	private Boolean hasFruitsId;

	public String getFullName() { return fullName; }
	public void setFullName(String fullName) { this.fullName = fullName; }
	public String getEmail() { return email; }
	public void setEmail(String email) { this.email = email; }
	public String getPreferredLanguage() { return preferredLanguage; }
	public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
	public String getVillage() { return village; }
	public void setVillage(String village) { this.village = village; }
	public String getTaluk() { return taluk; }
	public void setTaluk(String taluk) { this.taluk = taluk; }
	public String getDistrict() { return district; }
	public void setDistrict(String district) { this.district = district; }
	public String getState() { return state; }
	public void setState(String state) { this.state = state; }
	public String getPincode() { return pincode; }
	public void setPincode(String pincode) { this.pincode = pincode; }
	public BigDecimal getTotalLandAcres() { return totalLandAcres; }
	public void setTotalLandAcres(BigDecimal totalLandAcres) { this.totalLandAcres = totalLandAcres; }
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
	public Integer getFarmingExperienceYears() { return farmingExperienceYears; }
	public void setFarmingExperienceYears(Integer farmingExperienceYears) { this.farmingExperienceYears = farmingExperienceYears; }
	public String getPrimarySoilType() { return primarySoilType; }
	public void setPrimarySoilType(String primarySoilType) { this.primarySoilType = primarySoilType; }
	public boolean isIrrigationAccess() { return irrigationAccess; }
	public void setIrrigationAccess(boolean irrigationAccess) { this.irrigationAccess = irrigationAccess; }
	public Boolean getHasBankAccount() { return hasBankAccount; }
	public void setHasBankAccount(Boolean hasBankAccount) { this.hasBankAccount = hasBankAccount; }
	public Boolean getHasAadhaar() { return hasAadhaar; }
	public void setHasAadhaar(Boolean hasAadhaar) { this.hasAadhaar = hasAadhaar; }
	public Boolean getHasFruitsId() { return hasFruitsId; }
	public void setHasFruitsId(Boolean hasFruitsId) { this.hasFruitsId = hasFruitsId; }
}
