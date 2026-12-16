package com.krushimitra.utils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import com.krushimitra.constants.AppConstants;

/**
 * Date and time formatting utilities standardized for IST (Asia/Kolkata).
 */
public final class DateTimeUtils {

	public static final ZoneId IST_ZONE = ZoneId.of(AppConstants.DEFAULT_TIMEZONE);
	private static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

	private DateTimeUtils() {
	}

	public static LocalDate todayIst() {
		return LocalDate.now(IST_ZONE);
	}

	public static String formatIst(Instant instant) {
		if (instant == null) {
			return "";
		}
		return DISPLAY_DATE_TIME.format(instant.atZone(IST_ZONE));
	}
}
