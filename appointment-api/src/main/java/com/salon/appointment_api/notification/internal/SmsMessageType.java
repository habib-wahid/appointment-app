package com.salon.appointment_api.notification.internal;

/** Which SMS to send: N1 (confirmed, rescheduled, cancelled) or N2 (reminder). */
public enum SmsMessageType {

	CONFIRMED,
	RESCHEDULED,
	CANCELLED,
	REMINDER

}
