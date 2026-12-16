package com.krushimitra.constants;

public enum NotificationPriority {
	LOW("bg-secondary"),
	NORMAL("bg-info text-dark"),
	HIGH("bg-warning text-dark"),
	URGENT("bg-danger");

	private final String badgeClass;

	NotificationPriority(String badgeClass) {
		this.badgeClass = badgeClass;
	}

	public String getBadgeClass() {
		return badgeClass;
	}
}
