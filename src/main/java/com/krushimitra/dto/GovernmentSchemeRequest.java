package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class GovernmentSchemeRequest {

	@Size(max = 80)
	private String schemeCode;

	@NotBlank(message = "Scheme title is required")
	@Size(max = 200)
	private String titleEn;

	@Size(max = 200)
	private String titleKn;

	@NotBlank(message = "Level is required")
	private String level = "CENTRAL";

	@Size(max = 80)
	private String stateName;

	@Size(max = 500)
	private String applicableDistricts;

	@Size(max = 500)
	private String eligibleCrops;

	private BigDecimal minLandAcres;
	private BigDecimal maxLandAcres;
	private Boolean requiresLandOwnership;
	private Boolean requiresIrrigation;

	@Size(max = 300)
	private String requiredFarmingActivities;

	private boolean requiresFruitsId = false;
	private boolean requiresBankAccount = true;

	@NotBlank(message = "Category is required")
	@Size(max = 80)
	private String category;

	@Size(max = 180)
	private String department = "Department of Agriculture";

	@NotBlank(message = "Summary is required")
	private String summary;

	private String summaryKn;

	@NotBlank(message = "Eligibility is required")
	private String eligibility;

	private String eligibilityKn;

	@NotBlank(message = "Required documents are required")
	private String requiredDocuments;

	private String requiredDocumentsKn;

	@NotBlank(message = "Application process is required")
	private String applicationProcess;

	private String applicationProcessKn;
	private String benefitsEn;
	private String benefitsKn;

	@NotBlank(message = "Official URL is required")
	@Size(max = 500)
	private String officialUrl;

	@Size(max = 200)
	private String officialSourceName = "Official Government Portal";

	private LocalDate announcementDate;
	private LocalDate deadlineDate;
	private LocalDate lastVerifiedDate;

	@Size(max = 30)
	private String schemeStatus = "ACTIVE";

	private boolean eligibilityVerified = true;

	public String getSchemeCode() { return schemeCode; }
	public void setSchemeCode(String schemeCode) { this.schemeCode = schemeCode; }
	public String getTitleEn() { return titleEn; }
	public void setTitleEn(String titleEn) { this.titleEn = titleEn; }
	public String getTitleKn() { return titleKn; }
	public void setTitleKn(String titleKn) { this.titleKn = titleKn; }
	public String getLevel() { return level; }
	public void setLevel(String level) { this.level = level; }
	public String getStateName() { return stateName; }
	public void setStateName(String stateName) { this.stateName = stateName; }
	public String getApplicableDistricts() { return applicableDistricts; }
	public void setApplicableDistricts(String applicableDistricts) { this.applicableDistricts = applicableDistricts; }
	public String getEligibleCrops() { return eligibleCrops; }
	public void setEligibleCrops(String eligibleCrops) { this.eligibleCrops = eligibleCrops; }
	public BigDecimal getMinLandAcres() { return minLandAcres; }
	public void setMinLandAcres(BigDecimal minLandAcres) { this.minLandAcres = minLandAcres; }
	public BigDecimal getMaxLandAcres() { return maxLandAcres; }
	public void setMaxLandAcres(BigDecimal maxLandAcres) { this.maxLandAcres = maxLandAcres; }
	public Boolean getRequiresLandOwnership() { return requiresLandOwnership; }
	public void setRequiresLandOwnership(Boolean requiresLandOwnership) { this.requiresLandOwnership = requiresLandOwnership; }
	public Boolean getRequiresIrrigation() { return requiresIrrigation; }
	public void setRequiresIrrigation(Boolean requiresIrrigation) { this.requiresIrrigation = requiresIrrigation; }
	public String getRequiredFarmingActivities() { return requiredFarmingActivities; }
	public void setRequiredFarmingActivities(String requiredFarmingActivities) { this.requiredFarmingActivities = requiredFarmingActivities; }
	public boolean isRequiresFruitsId() { return requiresFruitsId; }
	public void setRequiresFruitsId(boolean requiresFruitsId) { this.requiresFruitsId = requiresFruitsId; }
	public boolean isRequiresBankAccount() { return requiresBankAccount; }
	public void setRequiresBankAccount(boolean requiresBankAccount) { this.requiresBankAccount = requiresBankAccount; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public String getDepartment() { return department; }
	public void setDepartment(String department) { this.department = department; }
	public String getSummary() { return summary; }
	public void setSummary(String summary) { this.summary = summary; }
	public String getSummaryKn() { return summaryKn; }
	public void setSummaryKn(String summaryKn) { this.summaryKn = summaryKn; }
	public String getEligibility() { return eligibility; }
	public void setEligibility(String eligibility) { this.eligibility = eligibility; }
	public String getEligibilityKn() { return eligibilityKn; }
	public void setEligibilityKn(String eligibilityKn) { this.eligibilityKn = eligibilityKn; }
	public String getRequiredDocuments() { return requiredDocuments; }
	public void setRequiredDocuments(String requiredDocuments) { this.requiredDocuments = requiredDocuments; }
	public String getRequiredDocumentsKn() { return requiredDocumentsKn; }
	public void setRequiredDocumentsKn(String requiredDocumentsKn) { this.requiredDocumentsKn = requiredDocumentsKn; }
	public String getApplicationProcess() { return applicationProcess; }
	public void setApplicationProcess(String applicationProcess) { this.applicationProcess = applicationProcess; }
	public String getApplicationProcessKn() { return applicationProcessKn; }
	public void setApplicationProcessKn(String applicationProcessKn) { this.applicationProcessKn = applicationProcessKn; }
	public String getBenefitsEn() { return benefitsEn; }
	public void setBenefitsEn(String benefitsEn) { this.benefitsEn = benefitsEn; }
	public String getBenefitsKn() { return benefitsKn; }
	public void setBenefitsKn(String benefitsKn) { this.benefitsKn = benefitsKn; }
	public String getOfficialUrl() { return officialUrl; }
	public void setOfficialUrl(String officialUrl) { this.officialUrl = officialUrl; }
	public String getOfficialSourceName() { return officialSourceName; }
	public void setOfficialSourceName(String officialSourceName) { this.officialSourceName = officialSourceName; }
	public LocalDate getAnnouncementDate() { return announcementDate; }
	public void setAnnouncementDate(LocalDate announcementDate) { this.announcementDate = announcementDate; }
	public LocalDate getDeadlineDate() { return deadlineDate; }
	public void setDeadlineDate(LocalDate deadlineDate) { this.deadlineDate = deadlineDate; }
	public LocalDate getLastVerifiedDate() { return lastVerifiedDate; }
	public void setLastVerifiedDate(LocalDate lastVerifiedDate) { this.lastVerifiedDate = lastVerifiedDate; }
	public String getSchemeStatus() { return schemeStatus; }
	public void setSchemeStatus(String schemeStatus) { this.schemeStatus = schemeStatus; }
	public boolean isEligibilityVerified() { return eligibilityVerified; }
	public void setEligibilityVerified(boolean eligibilityVerified) { this.eligibilityVerified = eligibilityVerified; }
}
