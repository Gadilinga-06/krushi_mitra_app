package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.RoleName;
import com.krushimitra.dto.AdvisorQueryCreateRequest;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FarmerDashboardDto;
import com.krushimitra.dto.FinancialEntryRequest;
import com.krushimitra.dto.MarketPriceSummaryDto;
import com.krushimitra.dto.WeatherSummaryDto;
import com.krushimitra.entity.AdvisorQuery;
import com.krushimitra.entity.Crop;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.FarmerExpense;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.MarketPrice;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.User;
import com.krushimitra.entity.WeatherRecord;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorArticleRepository;
import com.krushimitra.repository.AdvisorQueryRepository;
import com.krushimitra.repository.AgriculturalAnnouncementRepository;
import com.krushimitra.repository.CropActivityRepository;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.GovernmentSchemeRepository;
import com.krushimitra.repository.MarketPriceRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.repository.WeatherRecordRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.FarmerDashboardService;
import com.krushimitra.utils.DateTimeUtils;

@Service
public class FarmerDashboardServiceImpl implements FarmerDashboardService {

	private static final Set<String> SUPPORTED_LANGUAGES = Set.of("kn", "en", "hi", "te", "ta");

	private final UserRepository userRepository;
	private final FarmerProfileRepository farmerProfileRepository;
	private final FarmRepository farmRepository;
	private final FarmFieldRepository farmFieldRepository;
	private final CropRepository cropRepository;
	private final CropCycleRepository cropCycleRepository;
	private final CropActivityRepository cropActivityRepository;
	private final WeatherRecordRepository weatherRecordRepository;
	private final MarketPriceRepository marketPriceRepository;
	private final DiseaseRecordRepository diseaseRecordRepository;
	private final FarmerExpenseRepository farmerExpenseRepository;
	private final GovernmentSchemeRepository governmentSchemeRepository;
	private final AgriculturalAnnouncementRepository announcementRepository;
	private final NotificationRepository notificationRepository;
	private final AdvisorQueryRepository advisorQueryRepository;
	private final AdvisorArticleRepository advisorArticleRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;
	private final FarmManagementService farmManagementService;
	private final CropManagementService cropManagementService;

	public FarmerDashboardServiceImpl(
			UserRepository userRepository,
			FarmerProfileRepository farmerProfileRepository,
			FarmRepository farmRepository,
			FarmFieldRepository farmFieldRepository,
			CropRepository cropRepository,
			CropCycleRepository cropCycleRepository,
			CropActivityRepository cropActivityRepository,
			WeatherRecordRepository weatherRecordRepository,
			MarketPriceRepository marketPriceRepository,
			DiseaseRecordRepository diseaseRecordRepository,
			FarmerExpenseRepository farmerExpenseRepository,
			GovernmentSchemeRepository governmentSchemeRepository,
			AgriculturalAnnouncementRepository announcementRepository,
			NotificationRepository notificationRepository,
			AdvisorQueryRepository advisorQueryRepository,
			AdvisorArticleRepository advisorArticleRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService,
			FarmManagementService farmManagementService,
			CropManagementService cropManagementService) {
		this.userRepository = userRepository;
		this.farmerProfileRepository = farmerProfileRepository;
		this.farmRepository = farmRepository;
		this.farmFieldRepository = farmFieldRepository;
		this.cropRepository = cropRepository;
		this.cropCycleRepository = cropCycleRepository;
		this.cropActivityRepository = cropActivityRepository;
		this.weatherRecordRepository = weatherRecordRepository;
		this.marketPriceRepository = marketPriceRepository;
		this.diseaseRecordRepository = diseaseRecordRepository;
		this.farmerExpenseRepository = farmerExpenseRepository;
		this.governmentSchemeRepository = governmentSchemeRepository;
		this.announcementRepository = announcementRepository;
		this.notificationRepository = notificationRepository;
		this.advisorQueryRepository = advisorQueryRepository;
		this.advisorArticleRepository = advisorArticleRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
		this.farmManagementService = farmManagementService;
		this.cropManagementService = cropManagementService;
	}

	@Override
	@Transactional(readOnly = true)
	public FarmerDashboardDto getDashboard(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		FarmerProfile profile = farmerProfileRepository.findByUserIdAndTenantId(farmerId, tenantId).orElse(null);
		String state = profile != null && StringUtils.hasText(profile.getState()) ? profile.getState() : "Karnataka";
		String district = profile != null && StringUtils.hasText(profile.getDistrict()) ? profile.getDistrict() : "";
		String locationLabel = StringUtils.hasText(district) ? district + ", " + state : state;

		long unreadCount = notificationRepository.countByTenantIdAndUserIdAndReadFalse(tenantId, farmerId);
		var notifications = notificationRepository.findTop10ByTenantIdAndUserIdOrderByCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(n -> new FarmerDashboardDto.NotificationItem(
						n.getId(), n.getNotificationType(), n.getTitle(), n.getMessage(), n.isRead(), n.getCreatedAt()))
				.toList();

		WeatherSummaryDto weather = resolveWeather(state, district);
		List<MarketPriceSummaryDto> marketPrices = resolveMarketPrices(state);

		var farms = farmRepository.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(f -> new FarmerDashboardDto.FarmItem(
						f.getId(), f.getName(), f.getDistrict(), f.getState(),
						f.getTotalAreaAcres(), f.getWaterSource(), f.getOwnershipType()))
				.toList();

		var fields = farmFieldRepository.findAllByTenantIdAndFarmFarmerIdAndArchivedFalseOrderByNameAsc(
				tenantId, farmerId)
				.stream()
				.map(fl -> new FarmerDashboardDto.FieldItem(
						fl.getId(), fl.getFarm().getId(), fl.getFarm().getName(),
						fl.getName(), fl.getAreaAcres(), fl.getSoilType(), fl.getIrrigationType()))
				.toList();

		var availableCrops = cropRepository.findAvailableCropsForTenant(tenantId)
				.stream()
				.map(c -> new FarmerDashboardDto.CropOption(
						c.getId(), c.getNameEn(), c.getNameKn(), c.getSeason(), c.getDurationDays()))
				.toList();

		var cropCycles = cropCycleRepository.findAllByTenantIdAndFarmerIdOrderBySowingDateDesc(tenantId, farmerId)
				.stream()
				.map(cc -> new FarmerDashboardDto.CropCycleItem(
						cc.getId(), cc.getField().getName(), cc.getCrop().getNameEn(), cc.getCrop().getNameKn(),
						cc.getSeason(), cc.getSowingDate(), cc.getExpectedHarvestDate(), cc.getStatus()))
				.toList();

		var activities = cropActivityRepository.findUpcomingActivitiesForFarmer(
				tenantId, farmerId, DateTimeUtils.todayIst())
				.stream()
				.map(a -> new FarmerDashboardDto.CropActivityItem(
						a.getId(), a.getCropCycle().getCrop().getNameEn(), a.getActivityType(),
						a.getTitle(), a.getScheduledDate(), a.getStatus()))
				.toList();

		var diseases = diseaseRecordRepository.findTop10ByTenantIdAndFarmerIdOrderByCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(d -> new FarmerDashboardDto.DiseaseItem(
						d.getId(),
						d.getCrop() != null ? d.getCrop().getNameEn() : "General",
						d.getPredictedCondition(), d.getConfidenceScore(),
						d.getPreventiveMeasures(), d.getAdvisorNotes(), d.getStatus(), d.getCreatedAt()))
				.toList();

		BigDecimal totalExpenses = farmerExpenseRepository.sumByTenantAndFarmerAndEntryType(
				tenantId, farmerId, "EXPENSE");
		BigDecimal totalIncome = farmerExpenseRepository.sumByTenantAndFarmerAndEntryType(
				tenantId, farmerId, "INCOME");
		BigDecimal netProfitLoss = totalIncome.subtract(totalExpenses);

		var recentFinances = farmerExpenseRepository
				.findTop15ByTenantIdAndFarmerIdOrderByTransactionDateDescCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(e -> new FarmerDashboardDto.FinancialEntryItem(
						e.getId(), e.getEntryType(), e.getCategory(), e.getAmount(),
						e.getTransactionDate(), e.getDescription()))
				.toList();

		var schemes = governmentSchemeRepository.findActiveSchemesForTenant(tenantId, PageRequest.of(0, 6))
				.stream()
				.map(s -> new FarmerDashboardDto.SchemeItem(
						s.getId(), s.getTitleEn(), s.getTitleKn(), s.getLevel(), s.getStateName(),
						s.getCategory(), s.getSummary(), s.getOfficialUrl()))
				.toList();

		var announcements = announcementRepository.findActiveForTenant(tenantId, PageRequest.of(0, 5))
				.stream()
				.map(a -> new FarmerDashboardDto.AnnouncementItem(
						a.getId(), a.getTitleEn(), a.getTitleKn(), a.getBodyEn(), a.getBodyKn(),
						a.getPriority(), a.getPublishedAt()))
				.toList();

		var queries = advisorQueryRepository.findTop10ByTenantIdAndFarmerIdOrderByCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(q -> new FarmerDashboardDto.QueryItem(
						q.getId(), q.getSubject(), q.getQuestion(), q.getResponse(), q.getStatus(), q.getCreatedAt()))
				.toList();

		var articles = advisorArticleRepository.findTop5ByTenantIdAndPublishedTrueOrderByPublishedAtDesc(tenantId)
				.stream()
				.map(ar -> new FarmerDashboardDto.ArticleItem(
						ar.getId(), ar.getTitle(), ar.getCategory(), ar.getLanguageCode(),
						ar.getSummary(), ar.getAdvisor().getFullName(), ar.getPublishedAt()))
				.toList();

		return new FarmerDashboardDto(
				farmer.getFullName(),
				extractInitials(farmer.getFullName()),
				locationLabel,
				farmer.getPreferredLanguage(),
				unreadCount,
				notifications,
				weather,
				marketPrices,
				farms,
				fields,
				availableCrops,
				cropCycles,
				activities,
				diseases,
				totalExpenses,
				totalIncome,
				netProfitLoss,
				recentFinances,
				schemes,
				announcements,
				queries,
				articles
		);
	}

	@Override
	@Transactional
	public void addFarm(Long farmerId, FarmCreateRequest request) {
		farmManagementService.createFarm(farmerId, request);
	}

	@Override
	@Transactional
	public void addCropCycle(Long farmerId, CropCycleCreateRequest request) {
		cropManagementService.createCropCycle(farmerId, request);
	}

	@Override
	@Transactional
	public void addFinancialEntry(Long farmerId, FinancialEntryRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		String entryType = request.getEntryType().trim().toUpperCase();
		if (!entryType.equals("EXPENSE") && !entryType.equals("INCOME")) {
			throw new BusinessValidationException("Entry type must be EXPENSE or INCOME.");
		}
		if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
			throw new BusinessValidationException("Financial amount must be greater than zero.");
		}

		Farm farm = null;
		if (request.getFarmId() != null) {
			farm = farmRepository.findByIdAndTenantIdAndFarmerId(request.getFarmId(), tenantId, farmerId)
					.orElseThrow(() -> new ResourceNotFoundException("Farm not found in your account."));
		}

		FarmerExpense entry = new FarmerExpense();
		entry.setTenantId(tenantId);
		entry.setFarmer(farmer);
		entry.setFarm(farm);
		entry.setEntryType(entryType);
		entry.setCategory(request.getCategory().trim().toUpperCase());
		entry.setAmount(request.getAmount());
		entry.setTransactionDate(request.getTransactionDate());
		entry.setDescription(request.getDescription());
		entry.setPaymentMode(request.getPaymentMode());
		farmerExpenseRepository.save(entry);
	}

	@Override
	@Transactional
	public void submitAdvisorQuery(Long farmerId, AdvisorQueryCreateRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		Crop crop = null;
		if (request.getCropId() != null) {
			crop = cropRepository.findById(request.getCropId())
					.filter(c -> c.getTenantId() == null || c.getTenantId().equals(tenantId))
					.orElseThrow(() -> new ResourceNotFoundException("Crop not found."));
		}

		AdvisorQuery query = new AdvisorQuery();
		query.setTenantId(tenantId);
		query.setFarmer(farmer);
		query.setCrop(crop);
		query.setSubject(request.getSubject().trim());
		query.setQuestion(request.getQuestion().trim());
		query.setStatus("OPEN");
		advisorQueryRepository.save(query);
	}

	@Override
	@Transactional
	public void markNotificationRead(Long farmerId, Long notificationId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Notification notification = notificationRepository
				.findByIdAndTenantIdAndUserId(notificationId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
		notification.setRead(true);
		notificationRepository.save(notification);
	}

	@Override
	@Transactional
	public void updatePreferredLanguage(Long farmerId, String languageCode) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		String normalized = languageCode == null ? "kn" : languageCode.trim().toLowerCase();
		if (!SUPPORTED_LANGUAGES.contains(normalized)) {
			throw new BusinessValidationException("Unsupported language selection.");
		}
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));
		farmer.setPreferredLanguage(normalized);
		userRepository.save(farmer);
	}

	private WeatherSummaryDto resolveWeather(String state, String district) {
		WeatherRecord record = StringUtils.hasText(district)
				? weatherRecordRepository.findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc(
						state, district).orElse(null)
				: null;
		if (record == null) {
			record = weatherRecordRepository.findTopByOrderByRecordedAtDesc().orElse(null);
		}
		if (record == null) {
			return null;
		}
		return new WeatherSummaryDto(
				record.getDistrict(), record.getState(), record.getTemperatureCelsius(),
				record.getHumidityPercent(), record.getRainfallMm(), record.getWeatherCondition(),
				record.getAdvisoryMessage(), record.getRecordedAt(), record.isAlert());
	}

	private List<MarketPriceSummaryDto> resolveMarketPrices(String state) {
		List<MarketPrice> prices = marketPriceRepository
				.findByMarketLocationStateIgnoreCaseOrderByPriceDateDescSourceUpdatedAtDesc(
						state, PageRequest.of(0, 6));
		if (prices.isEmpty()) {
			prices = marketPriceRepository.findAllByOrderByPriceDateDescSourceUpdatedAtDesc(PageRequest.of(0, 6));
		}
		return prices.stream()
				.map(p -> new MarketPriceSummaryDto(
						p.getCommodity().getNameEn(),
						p.getCommodity().getNameKn(),
						p.getMarketLocation().getMarketName(),
						p.getMarketLocation().getDistrict(),
						p.getMarketLocation().getState(),
						p.getMinPrice(),
						p.getMaxPrice(),
						p.getModalPrice(),
						p.getCommodity().getUnit(),
						p.getPriceDate(),
						p.getSourceUpdatedAt()))
				.toList();
	}

	private String extractInitials(String fullName) {
		if (!StringUtils.hasText(fullName)) {
			return "KM";
		}
		String[] parts = fullName.trim().split("\\s+");
		if (parts.length == 1) {
			return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
		}
		return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
	}
}
