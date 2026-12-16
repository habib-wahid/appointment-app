package com.salon.appointment_api.notification.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The phase 1 default {@link SmsSender}: sends nothing and only logs the message. The phone number is
 * always masked in the log.
 */
public class LoggingSmsSender implements SmsSender {

	private static final Logger log = LoggerFactory.getLogger(LoggingSmsSender.class);

	@Override
	public void send(String phoneNumber, String text) {
		SmsLength length = SmsLength.of(text);
		log.info("SMS not sent (dummy sender) to {} [{} chars, {}, {} segment(s)]: {}",
				PhoneMasker.mask(phoneNumber), length.characters(), length.encoding(), length.segments(), text);
	}

}
