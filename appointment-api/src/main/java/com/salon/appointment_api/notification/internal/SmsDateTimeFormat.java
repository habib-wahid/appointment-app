package com.salon.appointment_api.notification.internal;

import com.salon.appointment_api.notification.SmsLanguage;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formats the appointment date and time for an SMS in the salon's zone.
 * <p>
 * English: {@code 19 Dec} and {@code 3:30 PM}. Bangla: {@code ১৯ ডিসেম্বর} and {@code বিকাল ৩:৩০}, with
 * Bangla digits and a time-of-day word instead of AM/PM. Bangla is spelled out here rather than taken from
 * the JDK locale data so the text does not change between JDK versions.
 */
final class SmsDateTimeFormat {

	private static final DateTimeFormatter ENGLISH_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
	private static final DateTimeFormatter ENGLISH_TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

	private static final String[] BANGLA_MONTHS = {
			"জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
			"জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর" };

	private SmsDateTimeFormat() {
	}

	static String date(ZonedDateTime time, SmsLanguage language) {
		return switch (language) {
			case ENGLISH -> ENGLISH_DATE.format(time);
			case BANGLA -> banglaDigits(Integer.toString(time.getDayOfMonth())) + " "
					+ BANGLA_MONTHS[time.getMonthValue() - 1];
		};
	}

	static String time(ZonedDateTime time, SmsLanguage language) {
		return switch (language) {
			case ENGLISH -> ENGLISH_TIME.format(time);
			case BANGLA -> {
				int hour12 = time.getHour() % 12 == 0 ? 12 : time.getHour() % 12;
				String clock = hour12 + ":" + String.format("%02d", time.getMinute());
				yield banglaDayPeriod(time.getHour()) + " " + banglaDigits(clock);
			}
		};
	}

	/** সকাল (morning), দুপুর (midday), বিকাল (afternoon), সন্ধ্যা (evening), রাত (night). */
	private static String banglaDayPeriod(int hour) {
		if (hour >= 4 && hour < 12) {
			return "সকাল";
		}
		if (hour >= 12 && hour < 15) {
			return "দুপুর";
		}
		if (hour >= 15 && hour < 18) {
			return "বিকাল";
		}
		if (hour >= 18 && hour < 20) {
			return "সন্ধ্যা";
		}
		return "রাত";
	}

	private static String banglaDigits(String text) {
		StringBuilder out = new StringBuilder(text.length());
		for (char c : text.toCharArray()) {
			out.append(c >= '0' && c <= '9' ? (char) ('০' + (c - '0')) : c);
		}
		return out.toString();
	}

}
