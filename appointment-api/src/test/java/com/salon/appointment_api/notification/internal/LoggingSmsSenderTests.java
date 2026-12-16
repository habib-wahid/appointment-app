package com.salon.appointment_api.notification.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class LoggingSmsSenderTests {

	@Test
	void logsTextAndMaskedPhoneNeverTheFullNumber(CapturedOutput output) {
		new LoggingSmsSender().send("+8801712345678", "Hello K7Q2");

		assertThat(output.getOut())
				.contains("+880 17** ***678")
				.contains("Hello K7Q2")
				.doesNotContain("1712345678");
	}

	@Test
	void logsUnicodeSegmentCountForBangla() {
		assertThat(SmsLength.of("ক".repeat(70))).isEqualTo(new SmsLength(70, "UCS-2", 1));
		assertThat(SmsLength.of("ক".repeat(71))).isEqualTo(new SmsLength(71, "UCS-2", 2));
		assertThat(SmsLength.of("a".repeat(160))).isEqualTo(new SmsLength(160, "GSM-7", 1));
		assertThat(SmsLength.of("a".repeat(161))).isEqualTo(new SmsLength(161, "GSM-7", 2));
	}

}
