package com.salon.appointment_api.notification.internal;

import com.salon.appointment_api.notification.AppointmentDetails;
import com.salon.appointment_api.notification.SmsLanguage;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;

/**
 * SMS texts for N1 (confirmed, rescheduled, cancelled) and N2 (reminder), in Bangla and English.
 * <p>
 * <strong>Keep them short.</strong> Bangla text is sent as Unicode (UCS-2): 70 characters fit in one
 * segment, 67 per segment once split, and each segment is billed. English ASCII text gets 160 / 153.
 * The manage link alone takes a good part of that, so do not add words lightly; {@link SmsLength} shows
 * the count in the log.
 * <p>
 * The Bangla wording needs a review by a native speaker before going live.
 */
public class SmsTemplates {

	private final String salonName;
	private final ZoneId zone;

	public SmsTemplates(String salonName, ZoneId zone) {
		this.salonName = Objects.requireNonNull(salonName, "salonName");
		this.zone = Objects.requireNonNull(zone, "zone");
	}

	public String render(SmsMessageType type, AppointmentDetails a, SmsLanguage language) {
		ZonedDateTime start = a.startsAt().atZone(zone);
		String date = SmsDateTimeFormat.date(start, language);
		String time = SmsDateTimeFormat.time(start, language);
		String code = a.bookingCode();
		return switch (language) {
			case ENGLISH -> switch (type) {
				case CONFIRMED -> "%s: Booking confirmed. Code %s. %s with %s, %s at %s. Change or cancel: %s"
						.formatted(salonName, code, a.serviceName(), a.barberName(), date, time, link(a));
				case RESCHEDULED -> "%s: Booking rescheduled. Code %s. %s with %s, %s at %s. Change or cancel: %s"
						.formatted(salonName, code, a.serviceName(), a.barberName(), date, time, link(a));
				case CANCELLED -> "%s: Booking %s for %s at %s is cancelled."
						.formatted(salonName, code, date, time);
				case REMINDER -> "%s: Reminder: %s with %s, %s at %s. Code %s."
						.formatted(salonName, a.serviceName(), a.barberName(), date, time, code);
			};
			case BANGLA -> switch (type) {
				case CONFIRMED -> "%s: বুকিং নিশ্চিত। কোড %s। %s, %s-এ %s-এর কাছে %s। বদলাতে বা বাতিল করতে: %s"
						.formatted(salonName, code, date, time, a.barberName(), a.serviceName(), link(a));
				case RESCHEDULED -> "%s: বুকিং বদলানো হয়েছে। কোড %s। %s, %s-এ %s-এর কাছে %s। বদলাতে বা বাতিল করতে: %s"
						.formatted(salonName, code, date, time, a.barberName(), a.serviceName(), link(a));
				case CANCELLED -> "%s: %s, %s-এর বুকিং %s বাতিল হয়েছে।"
						.formatted(salonName, date, time, code);
				case REMINDER -> "%s: মনে করিয়ে দিচ্ছি, %s, %s-এ %s-এর কাছে %s। কোড %s।"
						.formatted(salonName, date, time, a.barberName(), a.serviceName(), code);
			};
		};
	}

	private static String link(AppointmentDetails a) {
		return Objects.requireNonNull(a.manageLink(), "manageLink is required for this message");
	}

}
