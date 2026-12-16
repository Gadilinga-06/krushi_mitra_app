package com.krushimitra.constants;

public enum EligibilityStatus {
	LIKELY_ELIGIBLE("Likely Eligible", "bg-success"),
	POSSIBLY_ELIGIBLE_MORE_INFO("Possibly Eligible — More Information Required", "bg-warning text-dark"),
	APPEARS_INELIGIBLE("Appears Ineligible", "bg-danger"),
	ELIGIBILITY_NOT_VERIFIED("Eligibility Not Verified", "bg-secondary");

	private final String displayLabel;
	private final String badgeClass;

	EligibilityStatus(String displayLabel, String badgeClass) {
		this.displayLabel = displayLabel;
		this.badgeClass = badgeClass;
	}

	public String getDisplayLabel() {
		return displayLabel;
	}

	public String getBadgeClass() {
		return badgeClass;
	}
}
