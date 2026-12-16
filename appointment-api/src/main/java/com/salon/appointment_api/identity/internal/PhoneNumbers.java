package com.salon.appointment_api.identity.internal;

/** Normalizes Bangladeshi mobile numbers so {@code +880 1712-345678} and {@code 01712345678} match. */
final class PhoneNumbers {

	private PhoneNumbers() {
	}

	static String normalize(String raw) {
		String digits = raw.replaceAll("[^0-9]", "");
		if (digits.startsWith("880")) {
			digits = "0" + digits.substring(3);
		}
		return digits;
	}

}
