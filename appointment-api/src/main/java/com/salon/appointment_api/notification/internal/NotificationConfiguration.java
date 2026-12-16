package com.salon.appointment_api.notification.internal;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(NotificationProperties.class)
class NotificationConfiguration {

	/** The default sender in phase 1 (no real gateway yet, backlog 3.3 deferred). */
	@Bean
	@ConditionalOnProperty(name = "notification.sms.sender", havingValue = "logging", matchIfMissing = true)
	SmsSender loggingSmsSender() {
		return new LoggingSmsSender();
	}

	@Bean
	SmsTemplates smsTemplates(NotificationProperties properties) {
		return new SmsTemplates(properties.salonName(), properties.zone());
	}

}
