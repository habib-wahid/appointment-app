package com.salon.appointment_api.notification.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import com.salon.appointment_api.notification.AppointmentDetails;
import com.salon.appointment_api.notification.SmsLanguage;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class SmsTemplatesTests {

	static final ZoneId DHAKA = ZoneId.of("Asia/Dhaka");

	final SmsTemplates templates = new SmsTemplates("[SALON NAME]", DHAKA);

	// 09:30 UTC = 15:30 in Asia/Dhaka (UTC+6)
	final AppointmentDetails appointment = new AppointmentDetails(
			"K7Q2", "+8801712345678", "Haircut", "Rahim",
			Instant.parse("2026-12-19T09:30:00Z"), "https://example.test/m/abc");

	@Test
	void confirmedInEnglish_N1_C5() {
		assertThat(templates.render(SmsMessageType.CONFIRMED, appointment, SmsLanguage.ENGLISH)).isEqualTo(
				"[SALON NAME]: Booking confirmed. Code K7Q2. Haircut with Rahim, 19 Dec at 3:30 PM. "
						+ "Change or cancel: https://example.test/m/abc");
	}

	@Test
	void confirmedInBangla_N1_C5() {
		assertThat(templates.render(SmsMessageType.CONFIRMED, appointment, SmsLanguage.BANGLA)).isEqualTo(
				"[SALON NAME]: বুকিং নিশ্চিত। কোড K7Q2। ১৯ ডিসেম্বর, বিকাল ৩:৩০-এ Rahim-এর কাছে Haircut। "
						+ "বদলাতে বা বাতিল করতে: https://example.test/m/abc");
	}

	@Test
	void rescheduledInEnglish_N1() {
		assertThat(templates.render(SmsMessageType.RESCHEDULED, appointment, SmsLanguage.ENGLISH)).isEqualTo(
				"[SALON NAME]: Booking rescheduled. Code K7Q2. Haircut with Rahim, 19 Dec at 3:30 PM. "
						+ "Change or cancel: https://example.test/m/abc");
	}

	@Test
	void rescheduledInBangla_N1() {
		assertThat(templates.render(SmsMessageType.RESCHEDULED, appointment, SmsLanguage.BANGLA)).isEqualTo(
				"[SALON NAME]: বুকিং বদলানো হয়েছে। কোড K7Q2। ১৯ ডিসেম্বর, বিকাল ৩:৩০-এ Rahim-এর কাছে Haircut। "
						+ "বদলাতে বা বাতিল করতে: https://example.test/m/abc");
	}

	@Test
	void cancelledInEnglish_N1() {
		assertThat(templates.render(SmsMessageType.CANCELLED, appointment, SmsLanguage.ENGLISH))
				.isEqualTo("[SALON NAME]: Booking K7Q2 for 19 Dec at 3:30 PM is cancelled.");
	}

	@Test
	void cancelledInBangla_N1() {
		assertThat(templates.render(SmsMessageType.CANCELLED, appointment, SmsLanguage.BANGLA))
				.isEqualTo("[SALON NAME]: ১৯ ডিসেম্বর, বিকাল ৩:৩০-এর বুকিং K7Q2 বাতিল হয়েছে।");
	}

	@Test
	void cancelledNeedsNoManageLink_N1() {
		AppointmentDetails noLink = new AppointmentDetails(
				"K7Q2", "+8801712345678", "Haircut", "Rahim", appointment.startsAt(), null);

		assertThat(templates.render(SmsMessageType.CANCELLED, noLink, SmsLanguage.ENGLISH)).contains("K7Q2");
		assertThatNullPointerException()
				.isThrownBy(() -> templates.render(SmsMessageType.CONFIRMED, noLink, SmsLanguage.ENGLISH));
	}

	@Test
	void reminderInEnglish_N2() {
		assertThat(templates.render(SmsMessageType.REMINDER, appointment, SmsLanguage.ENGLISH))
				.isEqualTo("[SALON NAME]: Reminder: Haircut with Rahim, 19 Dec at 3:30 PM. Code K7Q2.");
	}

	@Test
	void reminderInBangla_N2() {
		assertThat(templates.render(SmsMessageType.REMINDER, appointment, SmsLanguage.BANGLA))
				.isEqualTo("[SALON NAME]: মনে করিয়ে দিচ্ছি, ১৯ ডিসেম্বর, বিকাল ৩:৩০-এ Rahim-এর কাছে Haircut। কোড K7Q2।");
	}

	@Test
	void showsTimeInAsiaDhakaEvenAcrossMidnightUtc() {
		// 18:30 UTC on 19 Dec = 00:30 on 20 Dec in Dhaka
		AppointmentDetails lateUtc = new AppointmentDetails(
				"K7Q2", "+8801712345678", "Haircut", "Rahim",
				Instant.parse("2026-12-19T18:30:00Z"), "https://example.test/m/abc");

		assertThat(templates.render(SmsMessageType.CANCELLED, lateUtc, SmsLanguage.ENGLISH))
				.contains("20 Dec at 12:30 AM");
		assertThat(templates.render(SmsMessageType.CANCELLED, lateUtc, SmsLanguage.BANGLA))
				.contains("২০ ডিসেম্বর, রাত ১২:৩০");
	}

	@Test
	void banglaTimeUsesDayPeriodWords() {
		assertThat(banglaTimeAt("2026-12-19T04:00:00Z")).contains("সকাল ১০:০০");   // 10:00
		assertThat(banglaTimeAt("2026-12-19T06:15:00Z")).contains("দুপুর ১২:১৫");  // 12:15
		assertThat(banglaTimeAt("2026-12-19T12:45:00Z")).contains("সন্ধ্যা ৬:৪৫"); // 18:45
		assertThat(banglaTimeAt("2026-12-19T15:00:00Z")).contains("রাত ৯:০০");     // 21:00
	}

	@Test
	void salonNameComesFromConfiguration() {
		SmsTemplates named = new SmsTemplates("Classic Cuts", DHAKA);

		assertThat(named.render(SmsMessageType.REMINDER, appointment, SmsLanguage.ENGLISH)).startsWith("Classic Cuts: ");
	}

	private String banglaTimeAt(String utc) {
		AppointmentDetails a = new AppointmentDetails(
				"K7Q2", "+8801712345678", "Haircut", "Rahim", Instant.parse(utc), null);
		return templates.render(SmsMessageType.CANCELLED, a, SmsLanguage.BANGLA);
	}

}
