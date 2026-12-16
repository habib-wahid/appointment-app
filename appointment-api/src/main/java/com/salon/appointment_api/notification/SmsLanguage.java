package com.salon.appointment_api.notification;

import java.util.Locale;

/**
 * Language of an SMS. Bangla is the default (requirements: "Bangla labels, with English as an option").
 */
public enum SmsLanguage {

	BANGLA,
	ENGLISH;

	/** {@code en*} maps to English; anything else, including {@code null}, to Bangla. */
	public static SmsLanguage from(Locale locale) {
		if (locale != null && "en".equals(locale.getLanguage())) {
			return ENGLISH;
		}
		return BANGLA;
	}

}
