package com.krushimitra.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "market_prices")
public class MarketPrice extends BaseEntity {

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "market_location_id", nullable = false)
	private MarketLocation marketLocation;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "commodity_id", nullable = false)
	private Commodity commodity;

	@Column(name = "variety", length = 100)
	private String variety;

	@Column(name = "grade", length = 50)
	private String grade;

	@Column(name = "price_date", nullable = false)
	private LocalDate priceDate;

	@Column(name = "min_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal minPrice;

	@Column(name = "max_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal maxPrice;

	@Column(name = "modal_price", nullable = false, precision = 12, scale = 2)
	private BigDecimal modalPrice;

	@Column(name = "arrival_quantity", precision = 12, scale = 2)
	private BigDecimal arrivalQuantity;

	@Column(name = "arrival_unit", length = 30)
	private String arrivalUnit = "Quintal";

	@Column(name = "original_unit", nullable = false, length = 30)
	private String originalUnit = "Quintal";

	@Column(name = "normalized_unit", nullable = false, length = 30)
	private String normalizedUnit = "Quintal";

	@Column(name = "data_source", nullable = false, length = 120)
	private String dataSource;

	@Column(name = "source_updated_at", nullable = false)
	private Instant sourceUpdatedAt;

	@Column(name = "retrieved_at", nullable = false)
	private Instant retrievedAt = Instant.now();

	@Column(name = "freshness_status", nullable = false, length = 20)
	private String freshnessStatus = "FRESH";

	@Column(name = "source_record_key", unique = true, length = 255)
	private String sourceRecordKey;

	public MarketLocation getMarketLocation() {
		return marketLocation;
	}

	public void setMarketLocation(MarketLocation marketLocation) {
		this.marketLocation = marketLocation;
	}

	public Commodity getCommodity() {
		return commodity;
	}

	public void setCommodity(Commodity commodity) {
		this.commodity = commodity;
	}

	public String getVariety() {
		return variety;
	}

	public void setVariety(String variety) {
		this.variety = variety;
	}

	public String getGrade() {
		return grade;
	}

	public void setGrade(String grade) {
		this.grade = grade;
	}

	public LocalDate getPriceDate() {
		return priceDate;
	}

	public void setPriceDate(LocalDate priceDate) {
		this.priceDate = priceDate;
	}

	public BigDecimal getMinPrice() {
		return minPrice;
	}

	public void setMinPrice(BigDecimal minPrice) {
		this.minPrice = minPrice;
	}

	public BigDecimal getMaxPrice() {
		return maxPrice;
	}

	public void setMaxPrice(BigDecimal maxPrice) {
		this.maxPrice = maxPrice;
	}

	public BigDecimal getModalPrice() {
		return modalPrice;
	}

	public void setModalPrice(BigDecimal modalPrice) {
		this.modalPrice = modalPrice;
	}

	public BigDecimal getArrivalQuantity() {
		return arrivalQuantity;
	}

	public void setArrivalQuantity(BigDecimal arrivalQuantity) {
		this.arrivalQuantity = arrivalQuantity;
	}

	public String getArrivalUnit() {
		return arrivalUnit;
	}

	public void setArrivalUnit(String arrivalUnit) {
		this.arrivalUnit = arrivalUnit;
	}

	public String getDataSource() {
		return dataSource;
	}

	public void setDataSource(String dataSource) {
		this.dataSource = dataSource;
	}

	public Instant getSourceUpdatedAt() {
		return sourceUpdatedAt;
	}

	public void setSourceUpdatedAt(Instant sourceUpdatedAt) {
		this.sourceUpdatedAt = sourceUpdatedAt;
	}

	public String getOriginalUnit() {
		return originalUnit;
	}

	public void setOriginalUnit(String originalUnit) {
		this.originalUnit = originalUnit;
	}

	public String getNormalizedUnit() {
		return normalizedUnit;
	}

	public void setNormalizedUnit(String normalizedUnit) {
		this.normalizedUnit = normalizedUnit;
	}

	public Instant getRetrievedAt() {
		return retrievedAt;
	}

	public void setRetrievedAt(Instant retrievedAt) {
		this.retrievedAt = retrievedAt;
	}

	public String getFreshnessStatus() {
		return freshnessStatus;
	}

	public void setFreshnessStatus(String freshnessStatus) {
		this.freshnessStatus = freshnessStatus;
	}

	public String getSourceRecordKey() {
		return sourceRecordKey;
	}

	public void setSourceRecordKey(String sourceRecordKey) {
		this.sourceRecordKey = sourceRecordKey;
	}
}
