package com.salon.appointment_api.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A service name in Bangla and English. Both are required. */
public record LocalizedName(
		@NotBlank @Size(max = 100) String bn,
		@NotBlank @Size(max = 100) String en) {
}
