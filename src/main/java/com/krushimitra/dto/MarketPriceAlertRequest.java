package com.krushimitra.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class MarketPriceAlertRequest {

	@NotBlank(message = "Commodity name is required")
	@Size(max = 120)
	private String commodityName;

	private Long marketLocationId;

	@NotBlank(message = "Alert condition is required")
	private String conditionType = "ABOVE";

	@NotNull(message = "Target price is required")
	@DecimalMin(value = "1.00", message = "Target price must be at least ₹1.00")
	private BigDecimal targetPrice;

	public String getCommodityName() { return commodityName; }
	public void setCommodityName(String commodityName) { this.commodityName = commodityName; }
	public Long getMarketLocationId() { return marketLocationId; }
	public void setMarketLocationId(Long marketLocationId) { this.marketLocationId = marketLocationId; }
	public String getConditionType() { return conditionType; }
	public void setConditionType(String conditionType) { this.conditionType = conditionType; }
	public BigDecimal getTargetPrice() { return targetPrice; }
	public void setTargetPrice(BigDecimal targetPrice) { this.targetPrice = targetPrice; }
}
