package com.salon.appointment_api.notification.internal;

/**
 * Port to an SMS gateway. Phase 1 uses {@link LoggingSmsSender}; a real Bangladeshi gateway adapter
 * (backlog 3.3, deferred) implements this interface and is selected with {@code notification.sms.sender}.
 */
public interface SmsSender {

	/**
	 * @param phoneNumber recipient, as entered by the customer
	 * @param text        the full message text
	 */
	void send(String phoneNumber, String text);

}
