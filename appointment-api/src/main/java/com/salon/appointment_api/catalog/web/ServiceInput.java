package com.salon.appointment_api.catalog.web;

import java.math.BigDecimal;

import com.salon.appointment_api.catalog.LocalizedName;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Body of {@code POST /api/admin/services} and {@code PUT /api/admin/services/{id}} (A1).
 * Mirrors {@code ServiceInput} in types.ts. {@code price} is a decimal string such as "400.00".
 */
record ServiceInput(
		@NotNull @Valid LocalizedName name,
		@NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
		@NotNull @Positive Integer durationMin,
		@NotNull Boolean active) {
}
