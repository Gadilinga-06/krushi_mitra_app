package com.krushimitra.constants;

public enum SchemeApplicationStatus {
	INTERESTED("Interested"),
	DOCUMENTS_PENDING("Documents Pending"),
	READY_TO_APPLY("Ready to Apply"),
	SUBMITTED("Application Submitted"),
	UNDER_REVIEW("Under Review"),
	APPROVED("Approved"),
	REJECTED("Rejected"),
	COMPLETED("Completed");

	private final String displayLabel;

	SchemeApplicationStatus(String displayLabel) {
		this.displayLabel = displayLabel;
	}

	public String getDisplayLabel() {
		return displayLabel;
	}
}
