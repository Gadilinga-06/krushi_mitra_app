package com.krushimitra.constants;

public enum IncomeCategory {
	CROP_SALES("Crop Sales", "ಬೆಳೆ ಮಾರಾಟ"),
	VEGETABLE_SALES("Vegetable Sales", "ತರಕಾರಿ ಮಾರಾಟ"),
	FRUIT_SALES("Fruit Sales", "ಹಣ್ಣು ಮಾರಾಟ"),
	GRAIN_SALES("Grain Sales", "ಧಾನ್ಯ ಮಾರಾಟ"),
	DAIRY_INCOME("Dairy Income", "ಹೈನುಗಾರಿಕೆ ಆದಾಯ"),
	OTHER_AGRICULTURAL_INCOME("Other Agricultural Income", "ಇತರೆ ಕೃಷಿ ಆದಾಯ");

	private final String labelEn;
	private final String labelKn;

	IncomeCategory(String labelEn, String labelKn) {
		this.labelEn = labelEn;
		this.labelKn = labelKn;
	}

	public String getLabelEn() { return labelEn; }
	public String getLabelKn() { return labelKn; }
}
