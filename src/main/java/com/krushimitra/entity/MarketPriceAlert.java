package com.krushimitra.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "market_price_alerts")
public class MarketPriceAlert extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@Column(name = "commodity_name", nullable = false, length = 120)
	private String commodityName;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "market_location_id")
	private MarketLocation marketLocation;

	@Column(name = "market_name_label", length = 150)
	private String marketNameLabel;

	@Column(name = "condition_type", nullable = false, length = 30)
	private String conditionType = "ABOVE";

	@Column(name = "target_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal targetPrice;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@Column(name = "last_triggered_at")
	private Instant lastTriggeredAt;

	@Column(name = "last_triggered_price", precision = 12, scale = 2)
	private BigDecimal lastTriggeredPrice;

	public User getFarmer() { return farmer; }
	public void setFarmer(User farmer) { this.farmer = farmer; }
	public String getCommodityName() { return commodityName; }
	public void setCommodityName(String commodityName) { this.commodityName = commodityName; }
	public MarketLocation getMarketLocation() { return marketLocation; }
	public void setMarketLocation(MarketLocation marketLocation) { this.marketLocation = marketLocation; }
	public String getMarketNameLabel() { return marketNameLabel; }
	public void setMarketNameLabel(String marketNameLabel) { this.marketNameLabel = marketNameLabel; }
	public String getConditionType() { return conditionType; }
	public void setConditionType(String conditionType) { this.conditionType = conditionType; }
	public BigDecimal getTargetPrice() { return targetPrice; }
	public void setTargetPrice(BigDecimal targetPrice) { this.targetPrice = targetPrice; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
	public Instant getLastTriggeredAt() { return lastTriggeredAt; }
	public void setLastTriggeredAt(Instant lastTriggeredAt) { this.lastTriggeredAt = lastTriggeredAt; }
	public BigDecimal getLastTriggeredPrice() { return lastTriggeredPrice; }
	public void setLastTriggeredPrice(BigDecimal lastTriggeredPrice) { this.lastTriggeredPrice = lastTriggeredPrice; }
}
