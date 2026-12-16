package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "market_locations")
public class MarketLocation extends BaseEntity {

	@Column(name = "state", nullable = false, length = 80)
	private String state;

	@Column(name = "district", nullable = false, length = 100)
	private String district;

	@Column(name = "market_name", nullable = false, length = 150)
	private String marketName;

	@Column(name = "market_code", length = 80)
	private String marketCode;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getDistrict() {
		return district;
	}

	public void setDistrict(String district) {
		this.district = district;
	}

	public String getMarketName() {
		return marketName;
	}

	public void setMarketName(String marketName) {
		this.marketName = marketName;
	}

	public String getMarketCode() {
		return marketCode;
	}

	public void setMarketCode(String marketCode) {
		this.marketCode = marketCode;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}
