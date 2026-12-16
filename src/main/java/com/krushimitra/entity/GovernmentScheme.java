package com.krushimitra.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "government_schemes")
public class GovernmentScheme extends BaseEntity {

	@Column(name = "tenant_id")
	private Long tenantId;

	@Column(name = "scheme_code", length = 80, unique = true)
	private String schemeCode;

	@Column(name = "title_en", nullable = false, length = 200)
	private String titleEn;

	@Column(name = "title_kn", length = 200)
	private String titleKn;

	@Column(name = "level", nullable = false, length = 30)
	private String level = "CENTRAL";

	@Column(name = "state_name", length = 80)
	private String stateName;

	@Column(name = "applicable_districts", length = 500)
	private String applicableDistricts;

	@Column(name = "eligible_crops", length = 500)
	private String eligibleCrops;

	@Column(name = "min_land_acres", precision = 10, scale = 2)
	private BigDecimal minLandAcres;

	@Column(name = "max_land_acres", precision = 10, scale = 2)
	private BigDecimal maxLandAcres;

	@Column(name = "requires_land_ownership")
	private Boolean requiresLandOwnership;

	@Column(name = "requires_irrigation")
	private Boolean requiresIrrigation;

	@Column(name = "required_farming_activities", length = 300)
	private String requiredFarmingActivities;

	@Column(name = "requires_fruits_id", nullable = false)
	private boolean requiresFruitsId = false;

	@Column(name = "requires_bank_account", nullable = false)
	private boolean requiresBankAccount = true;

	@Column(name = "category", nullable = false, length = 80)
	private String category;

	@Column(name = "department", nullable = false, length = 180)
	private String department = "Department of Agriculture";

	@Column(name = "summary", nullable = false, columnDefinition = "TEXT")
	private String summary;

	@Column(name = "summary_kn", columnDefinition = "TEXT")
	private String summaryKn;

	@Column(name = "eligibility", nullable = false, columnDefinition = "TEXT")
	private String eligibility;

	@Column(name = "eligibility_kn", columnDefinition = "TEXT")
	private String eligibilityKn;

	@Column(name = "required_documents", nullable = false, columnDefinition = "TEXT")
	private String requiredDocuments;

	@Column(name = "required_documents_kn", columnDefinition = "TEXT")
	private String requiredDocumentsKn;

	@Column(name = "application_process", nullable = false, columnDefinition = "TEXT")
	private String applicationProcess;

	@Column(name = "application_process_kn", columnDefinition = "TEXT")
	private String applicationProcessKn;

	@Column(name = "benefits_en", columnDefinition = "TEXT")
	private String benefitsEn;

	@Column(name = "benefits_kn", columnDefinition = "TEXT")
	private String benefitsKn;

	@Column(name = "official_url", nullable = false, length = 500)
	private String officialUrl;

	@Column(name = "official_source_name", nullable = false, length = 200)
	private String officialSourceName = "Official Government Portal";

	@Column(name = "announcement_date")
	private LocalDate announcementDate;

	@Column(name = "deadline_date")
	private LocalDate deadlineDate;

	@Column(name = "last_verified_date")
	private LocalDate lastVerifiedDate;

	@Column(name = "scheme_status", nullable = false, length = 30)
	private String schemeStatus = "ACTIVE";

	@Column(name = "eligibility_verified", nullable = false)
	private boolean eligibilityVerified = true;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	public Long getTenantId() {
		return tenantId;
	}

	public void setTenantId(Long tenantId) {
		this.tenantId = tenantId;
	}

	public String getTitleEn() {
		return titleEn;
	}

	public void setTitleEn(String titleEn) {
		this.titleEn = titleEn;
	}

	public String getTitleKn() {
		return titleKn;
	}

	public void setTitleKn(String titleKn) {
		this.titleKn = titleKn;
	}

	public String getLevel() {
		return level;
	}

	public void setLevel(String level) {
		this.level = level;
	}

	public String getStateName() {
		return stateName;
	}

	public void setStateName(String stateName) {
		this.stateName = stateName;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getSummary() {
		return summary;
	}

	public void setSummary(String summary) {
		this.summary = summary;
	}

	public String getEligibility() {
		return eligibility;
	}

	public void setEligibility(String eligibility) {
		this.eligibility = eligibility;
	}

	public String getRequiredDocuments() {
		return requiredDocuments;
	}

	public void setRequiredDocuments(String requiredDocuments) {
		this.requiredDocuments = requiredDocuments;
	}

	public String getApplicationProcess() {
		return applicationProcess;
	}

	public void setApplicationProcess(String applicationProcess) {
		this.applicationProcess = applicationProcess;
	}

	public String getOfficialUrl() {
		return officialUrl;
	}

	public void setOfficialUrl(String officialUrl) {
		this.officialUrl = officialUrl;
	}

	public LocalDate getAnnouncementDate() {
		return announcementDate;
	}

	public void setAnnouncementDate(LocalDate announcementDate) {
		this.announcementDate = announcementDate;
	}

	public LocalDate getDeadlineDate() {
		return deadlineDate;
	}

	public void setDeadlineDate(LocalDate deadlineDate) {
		this.deadlineDate = deadlineDate;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public String getSchemeCode() { return schemeCode; }
	public void setSchemeCode(String schemeCode) { this.schemeCode = schemeCode; }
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
	public String getDepartment() { return department; }
	public void setDepartment(String department) { this.department = department; }
	public String getSummaryKn() { return summaryKn; }
	public void setSummaryKn(String summaryKn) { this.summaryKn = summaryKn; }
	public String getEligibilityKn() { return eligibilityKn; }
	public void setEligibilityKn(String eligibilityKn) { this.eligibilityKn = eligibilityKn; }
	public String getRequiredDocumentsKn() { return requiredDocumentsKn; }
	public void setRequiredDocumentsKn(String requiredDocumentsKn) { this.requiredDocumentsKn = requiredDocumentsKn; }
	public String getApplicationProcessKn() { return applicationProcessKn; }
	public void setApplicationProcessKn(String applicationProcessKn) { this.applicationProcessKn = applicationProcessKn; }
	public String getBenefitsEn() { return benefitsEn; }
	public void setBenefitsEn(String benefitsEn) { this.benefitsEn = benefitsEn; }
	public String getBenefitsKn() { return benefitsKn; }
	public void setBenefitsKn(String benefitsKn) { this.benefitsKn = benefitsKn; }
	public String getOfficialSourceName() { return officialSourceName; }
	public void setOfficialSourceName(String officialSourceName) { this.officialSourceName = officialSourceName; }
	public LocalDate getLastVerifiedDate() { return lastVerifiedDate; }
	public void setLastVerifiedDate(LocalDate lastVerifiedDate) { this.lastVerifiedDate = lastVerifiedDate; }
	public String getSchemeStatus() { return schemeStatus; }
	public void setSchemeStatus(String schemeStatus) { this.schemeStatus = schemeStatus; }
	public boolean isEligibilityVerified() { return eligibilityVerified; }
	public void setEligibilityVerified(boolean eligibilityVerified) { this.eligibilityVerified = eligibilityVerified; }
}
