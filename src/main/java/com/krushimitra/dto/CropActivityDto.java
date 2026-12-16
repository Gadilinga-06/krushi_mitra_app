package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CropActivityDto(
		Long id,
		String activityType,
		String title,
		String description,
		LocalDate scheduledDate,
		LocalDate completedDate,
		BigDecimal quantity,
		String quantityUnit,
		BigDecimal cost,
		String notes,
		String status,
		boolean reminderEnabled
) {
}
