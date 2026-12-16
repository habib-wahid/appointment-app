package com.salon.appointment_api.notification.internal;

/**
 * Rough SMS length: characters, encoding and segment count, so the log shows what a message would cost.
 * <p>
 * Any character outside 7-bit ASCII is treated as forcing UCS-2 (Unicode). Every Bangla SMS is therefore
 * Unicode: 70 characters in one segment, 67 per segment when split. ASCII-only English text gets 160 / 153.
 * This ignores the GSM-7 extension table, which is close enough for a cost hint.
 */
public record SmsLength(int characters, String encoding, int segments) {

	public static SmsLength of(String text) {
		int characters = text.codePointCount(0, text.length());
		boolean unicode = text.chars().anyMatch(c -> c > 0x7F);
		int single = unicode ? 70 : 160;
		int multi = unicode ? 67 : 153;
		int segments = characters <= single ? 1 : (characters + multi - 1) / multi;
		return new SmsLength(characters, unicode ? "UCS-2" : "GSM-7", segments);
	}

}
