package com.salon.appointment_api.notification;

import com.salon.appointment_api.notification.internal.SmsMessageType;
import com.salon.appointment_api.notification.internal.SmsSender;
import com.salon.appointment_api.notification.internal.SmsTemplates;
import org.springframework.stereotype.Service;

/**
 * Renders and sends the SMS for an appointment (N1, N2). Meant to be called by this module's own event
 * listeners once {@code booking} publishes its events (backlog 2.6), not by other modules directly.
 */
@Service
public class BookingNotifications {

	private final SmsTemplates templates;
	private final SmsSender sender;

	BookingNotifications(SmsTemplates templates, SmsSender sender) {
		this.templates = templates;
		this.sender = sender;
	}

	/** N1 / C5: the appointment was booked (online, walk-in or phone). */
	public void sendConfirmed(AppointmentDetails appointment, SmsLanguage language) {
		send(SmsMessageType.CONFIRMED, appointment, language);
	}

	/** N1: the appointment was rescheduled; {@code appointment} describes the new appointment. */
	public void sendRescheduled(AppointmentDetails appointment, SmsLanguage language) {
		send(SmsMessageType.RESCHEDULED, appointment, language);
	}

	/** N1: the appointment was cancelled by the customer or the owner. */
	public void sendCancelled(AppointmentDetails appointment, SmsLanguage language) {
		send(SmsMessageType.CANCELLED, appointment, language);
	}

	/** N2: reminder 1–2 hours before the start. Scheduling the reminder is backlog 3.2. */
	public void sendReminder(AppointmentDetails appointment, SmsLanguage language) {
		send(SmsMessageType.REMINDER, appointment, language);
	}

	private void send(SmsMessageType type, AppointmentDetails appointment, SmsLanguage language) {
		String text = templates.render(type, appointment, language);
		sender.send(appointment.customerPhone(), text);
	}

}
