package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record FarmerDashboardDto(
		String farmerName,
		String initials,
		String locationLabel,
		String preferredLanguage,
		long unreadNotificationsCount,
		List<NotificationItem> notifications,
		WeatherSummaryDto weather,
		List<MarketPriceSummaryDto> marketPrices,
		List<FarmItem> farms,
		List<FieldItem> fields,
		List<CropOption> availableCrops,
		List<CropCycleItem> cropCycles,
		List<CropActivityItem> upcomingActivities,
		List<DiseaseItem> diseaseRecords,
		BigDecimal totalExpenses,
		BigDecimal totalIncome,
		BigDecimal netProfitLoss,
		List<FinancialEntryItem> recentFinancialEntries,
		List<SchemeItem> schemes,
		List<AnnouncementItem> announcements,
		List<QueryItem> recentQueries,
		List<ArticleItem> publishedArticles
) {

	public record NotificationItem(Long id, String type, String title, String message, boolean read, Instant createdAt) {
	}

	public record FarmItem(Long id, String name, String district, String state, BigDecimal totalAreaAcres,
			String waterSource, String ownershipType) {
	}

	public record FieldItem(Long id, Long farmId, String farmName, String name, BigDecimal areaAcres,
			String soilType, String irrigationType) {
	}

	public record CropOption(Long id, String nameEn, String nameKn, String season, int durationDays) {
	}

	public record CropCycleItem(Long id, String fieldName, String cropName, String cropNameKn, String season,
			LocalDate sowingDate, LocalDate expectedHarvestDate, String status) {
	}

	public record CropActivityItem(Long id, String cropName, String activityType, String title,
			LocalDate scheduledDate, String status) {
	}

	public record DiseaseItem(Long id, String cropName, String predictedCondition, BigDecimal confidenceScore,
			String preventiveMeasures, String advisorNotes, String status, Instant createdAt) {
	}

	public record FinancialEntryItem(Long id, String entryType, String category, BigDecimal amount,
			LocalDate transactionDate, String description) {
	}

	public record SchemeItem(Long id, String titleEn, String titleKn, String level, String stateName,
			String category, String summary, String officialUrl) {
	}

	public record AnnouncementItem(Long id, String titleEn, String titleKn, String bodyEn, String bodyKn,
			String priority, Instant publishedAt) {
	}

	public record QueryItem(Long id, String subject, String question, String response, String status, Instant createdAt) {
	}

	public record ArticleItem(Long id, String title, String category, String languageCode, String summary,
			String advisorName, Instant publishedAt) {
	}
}
