package com.krushimitra.constants;

public enum ExpenseCategory {
	SEEDS("Seeds", "ಬೀಜಗಳು"),
	FERTILIZERS("Fertilizers", "ರಸಗೊಬ್ಬರಗಳು"),
	PESTICIDES("Pesticides", "ಕೀಟನಾಶಕಗಳು"),
	LABOUR("Labour", "ಕೂಲಿ ವೆಚ್ಚ"),
	IRRIGATION("Irrigation", "ನೀರಾವರಿ"),
	ELECTRICITY("Electricity", "ವಿದ್ಯುತ್"),
	DIESEL_FUEL("Diesel & Fuel", "ಡೀಸೆಲ್ ಮತ್ತು ಇಂಧನ"),
	MACHINERY_RENTAL("Machinery Rental", "ಯಂತ್ರೋಪಕರಣ ಬಾಡಿಗೆ"),
	EQUIPMENT_MAINTENANCE("Equipment Maintenance", "ಸಲಕರಣೆ ನಿರ್ವಹಣೆ"),
	LAND_PREPARATION("Land Preparation", "ಭೂಮಿ ಸಿದ್ಧತೆ"),
	HARVESTING("Harvesting", "ಕೊಯ್ಲು"),
	TRANSPORTATION("Transportation", "ಸಾಗಾಣಿಕೆ"),
	PACKAGING("Packaging", "ಪ್ಯಾಕೇಜಿಂಗ್"),
	OTHER_EXPENSES("Other Expenses", "ಇತರೆ ಖರ್ಚುಗಳು");

	private final String labelEn;
	private final String labelKn;

	ExpenseCategory(String labelEn, String labelKn) {
		this.labelEn = labelEn;
		this.labelKn = labelKn;
	}

	public String getLabelEn() { return labelEn; }
	public String getLabelKn() { return labelKn; }
}
