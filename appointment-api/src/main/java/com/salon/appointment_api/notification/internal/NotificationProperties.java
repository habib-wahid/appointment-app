package com.salon.appointment_api.notification.internal;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuration under {@code notification.*}.
 *
 * @param salonName name at the start of every SMS. Placeholder until the salon profile (backlog 0.2) exists.
 * @param zone      zone used to show times. Should come from the salon settings once 0.2 lands.
 *
 * TODO(0.2): salon name and zone are owned by {@code salon}. When 0.2 lands, either carry them on the
 * booking events or read them through {@code salon}'s public API (a new edge to add to
 * docs/architecture/modules.md and to allowedDependencies), then drop these properties.
 */
@ConfigurationProperties("notification")
public record NotificationProperties(
		@DefaultValue("[SALON NAME]") String salonName,
		@DefaultValue("Asia/Dhaka") ZoneId zone) {
}
