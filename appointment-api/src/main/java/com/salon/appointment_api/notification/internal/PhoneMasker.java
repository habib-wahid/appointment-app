package com.salon.appointment_api.notification.internal;

/**
 * Masks a phone number for logs. A full customer number must never be logged.
 * <p>
 * Bangladeshi mobile numbers ({@code +8801712345678}, {@code 8801712345678}, {@code 01712345678})
 * become {@code +880 17** ***678}. Anything else keeps only its last three digits.
 */
public final class PhoneMasker {

	private PhoneMasker() {
	}

	public static String mask(String phoneNumber) {
		String digits = phoneNumber == null ? "" : phoneNumber.replaceAll("\\D", "");
		String local = bangladeshLocalPart(digits);
		if (local != null) {
			return "+880 " + local.substring(0, 2) + "** ***" + local.substring(7);
		}
		if (digits.length() < 6) {
			return "***";
		}
		return "*".repeat(digits.length() - 3) + digits.substring(digits.length() - 3);
	}

	/** The 10 digits after the country code (e.g. {@code 1712345678}), or {@code null}. */
	private static String bangladeshLocalPart(String digits) {
		if (digits.length() == 13 && digits.startsWith("8801")) {
			return digits.substring(3);
		}
		if (digits.length() == 11 && digits.startsWith("01")) {
			return digits.substring(1);
		}
		return null;
	}

}
