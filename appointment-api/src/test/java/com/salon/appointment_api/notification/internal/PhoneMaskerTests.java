package com.salon.appointment_api.notification.internal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneMaskerTests {

	@ParameterizedTest
	@ValueSource(strings = { "+8801712345678", "8801712345678", "01712345678", "+880 1712-345678" })
	void masksBangladeshiMobileNumbers(String phone) {
		assertThat(PhoneMasker.mask(phone)).isEqualTo("+880 17** ***678");
	}

	@ParameterizedTest
	@CsvSource({ "+447700900123, *********123", "12345, ***" })
	void keepsOnlyLastThreeDigitsOfOtherNumbers(String phone, String masked) {
		assertThat(PhoneMasker.mask(phone)).isEqualTo(masked);
	}

	@ParameterizedTest
	@NullAndEmptySource
	void masksMissingNumbers(String phone) {
		assertThat(PhoneMasker.mask(phone)).isEqualTo("***");
	}

}
