package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "commodities")
public class Commodity extends BaseEntity {

	@Column(name = "name_en", nullable = false, unique = true, length = 120)
	private String nameEn;

	@Column(name = "name_kn", length = 120)
	private String nameKn;

	@Column(name = "category", nullable = false, length = 80)
	private String category;

	@Column(name = "unit", nullable = false, length = 30)
	private String unit = "Quintal";

	@Column(name = "active", nullable = false)
	private boolean active = true;

	public String getNameEn() {
		return nameEn;
	}

	public void setNameEn(String nameEn) {
		this.nameEn = nameEn;
	}

	public String getNameKn() {
		return nameKn;
	}

	public void setNameKn(String nameKn) {
		this.nameKn = nameKn;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}
