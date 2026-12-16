package com.salon.appointment_api.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.salon.appointment_api.notification.internal.SmsSender;
import com.salon.appointment_api.notification.internal.SmsTemplates;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

class BookingNotificationsTests {

	record Sent(String phoneNumber, String text) {
	}

	final List<Sent> sent = new ArrayList<>();
	final SmsSender sender = (phone, text) -> sent.add(new Sent(phone, text));
	final BookingNotifications notifications = new BookingNotifications(
			new SmsTemplates("[SALON NAME]", ZoneId.of("Asia/Dhaka")), sender);

	final AppointmentDetails appointment = new AppointmentDetails(
			"K7Q2", "+8801712345678", "Haircut", "Rahim",
			Instant.parse("2026-12-19T09:30:00Z"), "https://example.test/m/abc");

	@Test
	void sendsConfirmationToCustomerPhone_N1_C5() {
		notifications.sendConfirmed(appointment, SmsLanguage.ENGLISH);

		assertThat(sent).containsExactly(new Sent("+8801712345678",
				"[SALON NAME]: Booking confirmed. Code K7Q2. Haircut with Rahim, 19 Dec at 3:30 PM. "
						+ "Change or cancel: https://example.test/m/abc"));
	}

	@Test
	void sendsRescheduledCancelledAndReminderToCustomerPhone_N1_N2() {
		notifications.sendRescheduled(appointment, SmsLanguage.BANGLA);
		notifications.sendCancelled(appointment, SmsLanguage.BANGLA);
		notifications.sendReminder(appointment, SmsLanguage.BANGLA);

		assertThat(sent).hasSize(3).allSatisfy(s -> assertThat(s.phoneNumber()).isEqualTo("+8801712345678"));
		assertThat(sent.get(0).text()).contains("বুকিং বদলানো হয়েছে");
		assertThat(sent.get(1).text()).contains("বাতিল হয়েছে");
		assertThat(sent.get(2).text()).contains("মনে করিয়ে দিচ্ছি");
	}

	@Test
	void languageFollowsLocaleAndDefaultsToBangla() {
		assertThat(SmsLanguage.from(Locale.ENGLISH)).isEqualTo(SmsLanguage.ENGLISH);
		assertThat(SmsLanguage.from(Locale.forLanguageTag("en-BD"))).isEqualTo(SmsLanguage.ENGLISH);
		assertThat(SmsLanguage.from(Locale.forLanguageTag("bn-BD"))).isEqualTo(SmsLanguage.BANGLA);
		assertThat(SmsLanguage.from(null)).isEqualTo(SmsLanguage.BANGLA);
	}

}
