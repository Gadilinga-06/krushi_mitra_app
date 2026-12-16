package com.krushimitra.service.impl;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.RoleName;
import com.krushimitra.dto.MarketPriceAlertDto;
import com.krushimitra.dto.MarketPriceAlertRequest;
import com.krushimitra.dto.NotificationItemDto;
import com.krushimitra.dto.NotificationPreferenceDto;
import com.krushimitra.dto.NotificationPreferenceRequest;
import com.krushimitra.entity.MarketLocation;
import com.krushimitra.entity.MarketPriceAlert;
import com.krushimitra.entity.Notification;
import com.krushimitra.entity.NotificationPreference;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.MarketLocationRepository;
import com.krushimitra.repository.MarketPriceAlertRepository;
import com.krushimitra.repository.NotificationPreferenceRepository;
import com.krushimitra.repository.NotificationRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.NotificationCenterService;
import com.krushimitra.utils.DateTimeUtils;

@Service
public class NotificationCenterServiceImpl implements NotificationCenterService {

	private final NotificationRepository notificationRepository;
	private final NotificationPreferenceRepository preferenceRepository;
	private final MarketPriceAlertRepository priceAlertRepository;
	private final MarketLocationRepository marketLocationRepository;
	private final UserRepository userRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AuditLogService auditLogService;

	public NotificationCenterServiceImpl(
			NotificationRepository notificationRepository,
			NotificationPreferenceRepository preferenceRepository,
			MarketPriceAlertRepository priceAlertRepository,
			MarketLocationRepository marketLocationRepository,
			UserRepository userRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AuditLogService auditLogService) {
		this.notificationRepository = notificationRepository;
		this.preferenceRepository = preferenceRepository;
		this.priceAlertRepository = priceAlertRepository;
		this.marketLocationRepository = marketLocationRepository;
		this.userRepository = userRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.auditLogService = auditLogService;
	}

	@Override
	@Transactional(readOnly = true)
	public Page<NotificationItemDto> getNotifications(
			Long userId,
			String category,
			String readFilter,
			LocalDate fromDate,
			LocalDate toDate,
			int page,
			int size) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Boolean readBool = null;
		if ("UNREAD".equalsIgnoreCase(readFilter)) readBool = Boolean.FALSE;
		if ("READ".equalsIgnoreCase(readFilter)) readBool = Boolean.TRUE;

		Instant fromInst = fromDate != null ? fromDate.atStartOfDay(DateTimeUtils.IST_ZONE).toInstant() : null;
		Instant toInst = toDate != null ? toDate.plusDays(1).atStartOfDay(DateTimeUtils.IST_ZONE).toInstant() : null;

		return notificationRepository.findFilteredForUser(
						tenantId, userId,
						StringUtils.hasText(category) ? category.trim().toUpperCase(Locale.ROOT) : null,
						readBool, fromInst, toInst,
						PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)))
				.map(this::toNotificationDto);
	}

	@Override
	@Transactional(readOnly = true)
	public long getUnreadCount(Long userId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return notificationRepository.countByTenantIdAndUserIdAndReadFalse(tenantId, userId);
	}

	@Override
	@Transactional
	public void markAsRead(Long userId, Long notificationId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Notification n = notificationRepository.findByIdAndTenantIdAndUserId(notificationId, tenantId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
		n.setRead(true);
		notificationRepository.save(n);
	}

	@Override
	@Transactional
	public int markAllAsRead(Long userId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return notificationRepository.markAllReadForUser(tenantId, userId);
	}

	@Override
	@Transactional
	public void deleteNotification(Long userId, Long notificationId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		Notification n = notificationRepository.findByIdAndTenantIdAndUserId(notificationId, tenantId, userId)
				.orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
		notificationRepository.delete(n);
	}

	@Override
	@Transactional(readOnly = true)
	public NotificationPreferenceDto getPreferences(Long userId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		NotificationPreference pref = preferenceRepository.findByTenantIdAndUserId(tenantId, userId)
				.orElseGet(NotificationPreference::new);
		return toPreferenceDto(pref);
	}

	@Override
	@Transactional
	public NotificationPreferenceDto updatePreferences(Long userId, NotificationPreferenceRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User user = userRepository.findByIdAndTenantId(userId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("User account not found."));

		NotificationPreference pref = preferenceRepository.findByTenantIdAndUserId(tenantId, userId)
				.orElseGet(() -> {
					NotificationPreference p = new NotificationPreference();
					p.setTenantId(tenantId);
					p.setUser(user);
					return p;
				});

		pref.setWeatherAlertsEnabled(request.isWeatherAlertsEnabled());
		pref.setMarketAlertsEnabled(request.isMarketAlertsEnabled());
		pref.setCropRemindersEnabled(request.isCropRemindersEnabled());
		pref.setSchemeAlertsEnabled(request.isSchemeAlertsEnabled());
		pref.setAdvisorAlertsEnabled(request.isAdvisorAlertsEnabled());
		pref.setFinancialAlertsEnabled(request.isFinancialAlertsEnabled());
		pref.setEmailEnabled(request.isEmailEnabled());
		pref.setSmsEnabled(request.isSmsEnabled());
		pref.setPreferredLanguage(request.getPreferredLanguage().trim().toLowerCase(Locale.ROOT));
		pref.setQuietHoursEnabled(request.isQuietHoursEnabled());
		pref.setQuietStartHour(request.getQuietStartHour());
		pref.setQuietEndHour(request.getQuietEndHour());
		pref.setFrequencyMode(request.getFrequencyMode().trim().toUpperCase(Locale.ROOT));
		pref = preferenceRepository.save(pref);

		auditLogService.log(tenantId, userId, RoleName.ROLE_FARMER.name(),
				"NOTIFICATION_PREFERENCES_UPDATED", "NotificationPreference", String.valueOf(pref.getId()),
				null, "Updated alert preferences and quiet hours");
		return toPreferenceDto(pref);
	}

	@Override
	@Transactional(readOnly = true)
	public List<MarketPriceAlertDto> getPriceAlerts(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return priceAlertRepository.findAllByTenantIdAndFarmerIdOrderByCreatedAtDesc(tenantId, farmerId)
				.stream()
				.map(this::toAlertDto)
				.toList();
	}

	@Override
	@Transactional
	public MarketPriceAlertDto createPriceAlert(Long farmerId, MarketPriceAlertRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User farmer = userRepository.findByIdAndTenantId(farmerId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Farmer account not found."));

		String cond = request.getConditionType().trim().toUpperCase(Locale.ROOT);
		if (!List.of("ABOVE", "BELOW", "PRICE_CHANGE").contains(cond)) {
			throw new BusinessValidationException("Alert condition must be ABOVE, BELOW, or PRICE_CHANGE.");
		}

		MarketLocation market = null;
		String marketLabel = "All Markets";
		if (request.getMarketLocationId() != null) {
			market = marketLocationRepository.findById(request.getMarketLocationId())
					.orElseThrow(() -> new ResourceNotFoundException("Selected market not found."));
			marketLabel = market.getMarketName() + " (" + market.getDistrict() + ")";
		}

		MarketPriceAlert alert = new MarketPriceAlert();
		alert.setTenantId(tenantId);
		alert.setFarmer(farmer);
		alert.setCommodityName(request.getCommodityName().trim());
		alert.setMarketLocation(market);
		alert.setMarketNameLabel(marketLabel);
		alert.setConditionType(cond);
		alert.setTargetPrice(request.getTargetPrice());
		alert.setActive(true);
		alert = priceAlertRepository.save(alert);

		auditLogService.log(tenantId, farmerId, RoleName.ROLE_FARMER.name(),
				"MARKET_ALERT_CREATED", "MarketPriceAlert", String.valueOf(alert.getId()), null,
				alert.getCommodityName() + " " + cond + " ₹" + alert.getTargetPrice());
		return toAlertDto(alert);
	}

	@Override
	@Transactional
	public MarketPriceAlertDto togglePriceAlert(Long farmerId, Long alertId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		MarketPriceAlert alert = priceAlertRepository.findByIdAndTenantIdAndFarmerId(alertId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Market price alert not found."));
		alert.setActive(!alert.isActive());
		alert = priceAlertRepository.save(alert);
		return toAlertDto(alert);
	}

	@Override
	@Transactional
	public void deletePriceAlert(Long farmerId, Long alertId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		MarketPriceAlert alert = priceAlertRepository.findByIdAndTenantIdAndFarmerId(alertId, tenantId, farmerId)
				.orElseThrow(() -> new ResourceNotFoundException("Market price alert not found."));
		priceAlertRepository.delete(alert);
	}

	private NotificationItemDto toNotificationDto(Notification n) {
		return new NotificationItemDto(
				n.getId(),
				n.getNotificationType(),
				n.getCategory(),
				n.getPriority(),
				n.getDeliveryChannel(),
				n.getDeliveryStatus(),
				n.getTitle(),
				n.getMessage(),
				n.isRead(),
				n.getActionUrl(),
				n.getCreatedAt()
		);
	}

	private NotificationPreferenceDto toPreferenceDto(NotificationPreference p) {
		return new NotificationPreferenceDto(
				p.isWeatherAlertsEnabled(),
				p.isMarketAlertsEnabled(),
				p.isCropRemindersEnabled(),
				p.isSchemeAlertsEnabled(),
				p.isAdvisorAlertsEnabled(),
				p.isFinancialAlertsEnabled(),
				p.isEmailEnabled(),
				p.isSmsEnabled(),
				p.getPreferredLanguage(),
				p.isQuietHoursEnabled(),
				p.getQuietStartHour(),
				p.getQuietEndHour(),
				p.getFrequencyMode()
		);
	}

	private MarketPriceAlertDto toAlertDto(MarketPriceAlert a) {
		return new MarketPriceAlertDto(
				a.getId(),
				a.getCommodityName(),
				a.getMarketLocation() != null ? a.getMarketLocation().getId() : null,
				a.getMarketNameLabel(),
				a.getConditionType(),
				a.getTargetPrice(),
				a.isActive(),
				a.getLastTriggeredAt(),
				a.getLastTriggeredPrice()
		);
	}
}
