package com.krushimitra.scheduler;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.NotificationCategory;
import com.krushimitra.constants.NotificationPriority;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.CropCycle;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.MarketPrice;
import com.krushimitra.entity.MarketPriceAlert;
import com.krushimitra.entity.User;
import com.krushimitra.entity.WeatherRecord;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.repository.CropCycleRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.FarmerExpenseRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.MarketPriceAlertRepository;
import com.krushimitra.repository.MarketPriceRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.repository.WeatherRecordRepository;
import com.krushimitra.service.NotificationDispatchService;
import com.krushimitra.utils.DateTimeUtils;

/**
 * Evaluates genuine fresh Weather, Market Price threshold, and Financial harvest-income reminders,
 * and retries failed optional delivery attempts. Never generates fake weather or market alerts.
 */
@Component
public class SmartAlertScheduler {

	private static final Logger log = LoggerFactory.getLogger(SmartAlertScheduler.class);
	private static final BigDecimal HEAVY_RAIN_THRESHOLD_MM = new BigDecimal("50.00");
	private static final BigDecimal HIGH_TEMP_THRESHOLD_C = new BigDecimal("40.00");
	private static final BigDecimal LOW_TEMP_THRESHOLD_C = new BigDecimal("8.00");

	private final MarketPriceAlertRepository priceAlertRepository;
	private final MarketPriceRepository marketPriceRepository;
	private final WeatherRecordRepository weatherRecordRepository;
	private final FarmerProfileRepository farmerProfileRepository;
	private final FarmRepository farmRepository;
	private final CropCycleRepository cropCycleRepository;
	private final FarmerExpenseRepository expenseRepository;
	private final UserRepository userRepository;
	private final NotificationDispatchService dispatchService;
	private final AppProperties appProperties;

	public SmartAlertScheduler(
			MarketPriceAlertRepository priceAlertRepository,
			MarketPriceRepository marketPriceRepository,
			WeatherRecordRepository weatherRecordRepository,
			FarmerProfileRepository farmerProfileRepository,
			FarmRepository farmRepository,
			CropCycleRepository cropCycleRepository,
			FarmerExpenseRepository expenseRepository,
			UserRepository userRepository,
			NotificationDispatchService dispatchService,
			AppProperties appProperties) {
		this.priceAlertRepository = priceAlertRepository;
		this.marketPriceRepository = marketPriceRepository;
		this.weatherRecordRepository = weatherRecordRepository;
		this.farmerProfileRepository = farmerProfileRepository;
		this.farmRepository = farmRepository;
		this.cropCycleRepository = cropCycleRepository;
		this.expenseRepository = expenseRepository;
		this.userRepository = userRepository;
		this.dispatchService = dispatchService;
		this.appProperties = appProperties;
	}

	@Scheduled(cron = "${krushimitra.scheduler.smart-alerts-cron:0 45 * * * *}", zone = "Asia/Kolkata")
	@Transactional
	public void runHourlySmartAlerts() {
		int weatherCount = evaluateFreshWeatherAlerts();
		int marketCount = evaluateFreshMarketPriceAlerts();
		int retryCount = dispatchService.retryFailedDeliveries();
		if (weatherCount + marketCount + retryCount > 0) {
			log.info("SmartAlertScheduler dispatched weather={}, market={}, retried={}",
					weatherCount, marketCount, retryCount);
		}
	}

	@Scheduled(cron = "${krushimitra.scheduler.financial-reminders-cron:0 30 8 * * *}", zone = "Asia/Kolkata")
	@Transactional
	public void runDailyFinancialReminders() {
		evaluateHarvestIncomeReminders();
	}

	@Transactional
	public int evaluateFreshMarketPriceAlerts() {
		LocalDate today = DateTimeUtils.todayIst();
		LocalDate minFreshDate = today.minusDays(appProperties.getIntegrations().getMarketStaleDays());
		List<MarketPriceAlert> alerts = priceAlertRepository.findAllActiveAlertsWithFarmerAndMarket();
		int triggered = 0;

		for (MarketPriceAlert alert : alerts) {
			Long marketId = alert.getMarketLocation() != null ? alert.getMarketLocation().getId() : null;
			Page<MarketPrice> matches = marketPriceRepository.searchMarketPrices(
					null,
					null,
					marketId,
					alert.getCommodityName(),
					null,
					PageRequest.of(0, 1, Sort.by(
							Sort.Order.desc("priceDate"),
							Sort.Order.desc("sourceUpdatedAt"))));
			if (matches.isEmpty()) {
				continue;
			}
			MarketPrice latest = matches.getContent().get(0);
			if (latest.getPriceDate() == null || latest.getPriceDate().isBefore(minFreshDate)) {
				log.debug("Skipping stale market price for alert #{} ({})", alert.getId(), alert.getCommodityName());
				continue;
			}

			BigDecimal modal = latest.getModalPrice();
			boolean shouldTrigger = switch (alert.getConditionType()) {
				case "ABOVE" -> modal.compareTo(alert.getTargetPrice()) >= 0;
				case "BELOW" -> modal.compareTo(alert.getTargetPrice()) <= 0;
				case "PRICE_CHANGE" -> alert.getLastTriggeredPrice() == null
						|| modal.compareTo(alert.getLastTriggeredPrice()) != 0;
				default -> false;
			};

			if (!shouldTrigger) {
				continue;
			}
			if (alert.getLastTriggeredAt() != null
					&& alert.getLastTriggeredAt().isAfter(Instant.now().minus(12, ChronoUnit.HOURS))
					&& alert.getLastTriggeredPrice() != null
					&& alert.getLastTriggeredPrice().compareTo(modal) == 0) {
				continue;
			}

			try {
				TenantContext.setTenantId(alert.getTenantId());
				String marketName = latest.getMarketLocation().getMarketName();
				String title = "APMC Price Alert: " + latest.getCommodity().getNameEn()
						+ " ₹" + modal + "/" + latest.getArrivalUnit();
				String message = String.format("%s at %s (%s) reached modal price ₹%s on %s (Rule: %s ₹%s, Source: %s).",
						latest.getCommodity().getNameEn(), marketName, latest.getMarketLocation().getDistrict(),
						modal, latest.getPriceDate(), alert.getConditionType(), alert.getTargetPrice(),
						latest.getDataSource());

				var sent = dispatchService.dispatch(
						alert.getFarmer(),
						NotificationCategory.MARKET_PRICE_ALERT,
						NotificationPriority.HIGH,
						title,
						message,
						"/farmer/market-prices",
						12
				);
				if (sent != null) {
					alert.setLastTriggeredAt(Instant.now());
					alert.setLastTriggeredPrice(modal);
					priceAlertRepository.save(alert);
					triggered++;
				}
			} finally {
				TenantContext.clear();
			}
		}
		return triggered;
	}

	@Transactional
	public int evaluateFreshWeatherAlerts() {
		Instant freshCutoff = Instant.now().minus(appProperties.getIntegrations().getWeatherStaleHours(), ChronoUnit.HOURS);
		List<User> farmers = userRepository.findUsersByTenantAndRoleAndStatus(
				null, RoleName.ROLE_FARMER, UserStatus.ACTIVE);
		int sentCount = 0;

		for (User farmer : farmers) {
			FarmerProfile prof = farmerProfileRepository
					.findByUserIdAndTenantId(farmer.getId(), farmer.getTenantId())
					.orElse(null);
			String state = prof != null ? prof.getState() : null;
			String district = prof != null ? prof.getDistrict() : null;
			if (!StringUtils.hasText(state) || !StringUtils.hasText(district)) {
				List<Farm> activeFarms = farmRepository
						.findAllByTenantIdAndFarmerIdAndArchivedFalseOrderByCreatedAtDesc(farmer.getTenantId(), farmer.getId());
				if (activeFarms != null) {
					for (Farm farm : activeFarms) {
						if (StringUtils.hasText(farm.getState()) && StringUtils.hasText(farm.getDistrict())) {
							state = farm.getState();
							district = farm.getDistrict();
							break;
						}
					}
				}
			}
			if (!StringUtils.hasText(state) || !StringUtils.hasText(district)) {
				continue;
			}
			state = state.trim();
			district = district.trim();

			WeatherRecord obs = weatherRecordRepository
					.findTopByStateIgnoreCaseAndDistrictIgnoreCaseOrderByRecordedAtDesc(state, district)
					.orElse(null);
			if (obs == null || obs.getRetrievedAt() == null || obs.getRetrievedAt().isBefore(freshCutoff)
					|| (obs.getForecastDate() != null && obs.getForecastDate().isBefore(DateTimeUtils.todayIst()))) {
				log.debug("Weather data unavailable or stale for {}, {}; skipping alert.", district, state);
				continue;
			}

			NotificationCategory category = null;
			NotificationPriority priority = NotificationPriority.HIGH;
			if (obs.getRainfallMm() != null && obs.getRainfallMm().compareTo(HEAVY_RAIN_THRESHOLD_MM) >= 0) {
				category = NotificationCategory.HEAVY_RAIN_ALERT;
				priority = NotificationPriority.URGENT;
			} else if ((obs.getMaxTempCelsius() != null && obs.getMaxTempCelsius().compareTo(HIGH_TEMP_THRESHOLD_C) >= 0)
					|| (obs.getMinTempCelsius() != null && obs.getMinTempCelsius().compareTo(LOW_TEMP_THRESHOLD_C) <= 0)) {
				category = NotificationCategory.EXTREME_TEMP_ALERT;
			} else if (obs.isAlert()) {
				category = NotificationCategory.WEATHER_ALERT;
			}

			if (category == null) {
				continue;
			}

			try {
				TenantContext.setTenantId(farmer.getTenantId());
				String conditionText = StringUtils.hasText(obs.getWeatherCondition())
						? obs.getWeatherCondition()
						: "Weather Advisory";
				String dateLabel = obs.getForecastDate() != null
						? obs.getForecastDate().toString()
						: DateTimeUtils.todayIst().toString();
				String title = category.getDisplayLabel() + ": " + district;
				String message = String.format("%s recorded for %s, %s (Date: %s, Source: %s). %s",
						conditionText, district, state,
						dateLabel, obs.getSourceProvider(),
						StringUtils.hasText(obs.getAdvisoryMessage()) ? obs.getAdvisoryMessage() : "");
				if (dispatchService.dispatch(farmer, category, priority, title, message, "/farmer/weather", 12) != null) {
					sentCount++;
				}
			} finally {
				TenantContext.clear();
			}
		}
		return sentCount;
	}

	@Transactional
	public int evaluateHarvestIncomeReminders() {
		LocalDate cutoff = DateTimeUtils.todayIst().minusDays(7);
		List<CropCycle> harvested = cropCycleRepository.findHarvestedCyclesBetween(
				cutoff.minusDays(30), cutoff);
		int count = 0;

		for (CropCycle cycle : harvested) {
			try {
				TenantContext.setTenantId(cycle.getTenantId());
				var entries = expenseRepository.findAllByTenantIdAndFarmerIdAndCropCycleIdOrderByTransactionDateDesc(
						cycle.getTenantId(), cycle.getFarmer().getId(), cycle.getId());
				boolean hasIncome = entries.stream().anyMatch(e -> "INCOME".equalsIgnoreCase(e.getEntryType()));
				if (!hasIncome && !entries.isEmpty()) {
					String title = "Record Harvest Income: " + cycle.getCrop().getNameEn();
					String msg = "You recorded expenses for " + cycle.getCrop().getNameEn()
							+ " (HARVESTED). If you have sold the harvest, record actual sale income in Finance.";
					if (dispatchService.dispatch(
							cycle.getFarmer(), NotificationCategory.FINANCIAL_REMINDER,
							NotificationPriority.NORMAL, title, msg, "/farmer/finance", 168) != null) {
						count++;
					}
				}
			} finally {
				TenantContext.clear();
			}
		}
		return count;
	}
}
