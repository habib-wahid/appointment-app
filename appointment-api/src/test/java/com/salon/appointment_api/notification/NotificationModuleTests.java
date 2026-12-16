package com.salon.appointment_api.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.salon.appointment_api.TestcontainersConfiguration;
import com.salon.appointment_api.notification.internal.LoggingSmsSender;
import com.salon.appointment_api.notification.internal.SmsSender;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;

@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class NotificationModuleTests {

	@Autowired
	BookingNotifications notifications;

	@Autowired
	SmsSender sender;

	@Test
	void loggingSenderIsTheDefault_N1() {
		assertThat(notifications).isNotNull();
		assertThat(sender).isInstanceOf(LoggingSmsSender.class);
	}

}
