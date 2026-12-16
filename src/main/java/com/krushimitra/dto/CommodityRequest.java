package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CommodityRequest {

	@NotBlank(message = "Commodity name is required")
	@Size(max = 120)
	private String nameEn;

	@Size(max = 120)
	private String nameKn;

	@NotBlank(message = "Category is required")
	@Size(max = 80)
	private String category;

	@NotBlank(message = "Unit is required")
	@Size(max = 30)
	private String unit = "Quintal";

	public String getNameEn() { return nameEn; }
	public void setNameEn(String nameEn) { this.nameEn = nameEn; }
	public String getNameKn() { return nameKn; }
	public void setNameKn(String nameKn) { this.nameKn = nameKn; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }
}
