package com.salon.appointment_api.shared.web;

import java.util.List;

import com.salon.appointment_api.shared.ApiException;
import com.salon.appointment_api.shared.BusinessRuleViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ApiExceptionHandlerTests.ProbeController.class)
@AutoConfigureMockMvc(addFilters = false) // security is tested in identity; here only the error shape
@Import({ ApiExceptionHandler.class, ApiExceptionHandlerTests.ProbeController.class })
class ApiExceptionHandlerTests {

	@Autowired
	MockMvc mvc;

	@Test
	void conflictRuleViolationCarriesRuleIdAndExtraProperties() throws Exception {
		mvc.perform(get("/probe/conflict"))
			.andExpect(status().isConflict())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(409))
			.andExpect(jsonPath("$.title").value("Conflict"))
			.andExpect(jsonPath("$.detail").value("This time was just taken."))
			.andExpect(jsonPath("$.rule").value("BR1"))
			.andExpect(jsonPath("$.alternatives[0]").value("2026-12-18T04:00:00Z"))
			.andExpect(jsonPath("$.alternatives.length()").value(2))
			.andExpect(jsonPath("$", not(hasKey("code"))));
	}

	@Test
	void unprocessableRuleViolationIs422WithRuleId() throws Exception {
		mvc.perform(get("/probe/unprocessable"))
			.andExpect(status().isUnprocessableContent())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.status").value(422))
			.andExpect(jsonPath("$.rule").value("BR7"));
	}

	@Test
	void apiExceptionCarriesCode() throws Exception {
		mvc.perform(get("/probe/not-found"))
			.andExpect(status().isNotFound())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("NOT_FOUND"))
			.andExpect(jsonPath("$.detail").value("Booking not found."))
			.andExpect(jsonPath("$", not(hasKey("rule"))));
	}

	@Test
	void invalidBodyIs400WithFieldErrors() throws Exception {
		mvc.perform(post("/probe/validate").contentType(MediaType.APPLICATION_JSON)
			.content("{\"name\":\"\",\"count\":0}"))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("name", "count")))
			.andExpect(jsonPath("$.errors[0].message").isNotEmpty());
	}

	@Test
	void invalidRequestParamIs400WithFieldErrors() throws Exception {
		mvc.perform(get("/probe/param").param("count", "0"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
			.andExpect(jsonPath("$.errors[0].field").value("count"));
	}

	@Test
	void unreadableBodyIs400WithCode() throws Exception {
		mvc.perform(post("/probe/validate").contentType(MediaType.APPLICATION_JSON).content("{not json"))
			.andExpect(status().isBadRequest())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("BAD_REQUEST"));
	}

	@Test
	void wrongMethodIs405WithCode() throws Exception {
		mvc.perform(post("/probe/conflict"))
			.andExpect(status().isMethodNotAllowed())
			.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void unexpectedExceptionIs500WithoutLeakingMessage() throws Exception {
		mvc.perform(get("/probe/boom"))
			.andExpect(status().isInternalServerError())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
			.andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
			.andExpect(jsonPath("$.detail").value("Something went wrong. Please try again."));
	}

	record ProbeRequest(@NotBlank String name, @Min(1) int count) {
	}

	@RestController
	@RequestMapping("/probe")
	static class ProbeController {

		@GetMapping("/conflict")
		void conflict() {
			throw BusinessRuleViolationException.conflict("BR1", "This time was just taken.")
				.with("alternatives", List.of("2026-12-18T04:00:00Z", "2026-12-18T04:30:00Z"));
		}

		@GetMapping("/unprocessable")
		void unprocessable() {
			throw BusinessRuleViolationException.unprocessable("BR7", "Too late to change this booking.");
		}

		@GetMapping("/not-found")
		void notFound() {
			throw ApiException.notFound("Booking not found.");
		}

		@PostMapping("/validate")
		void validate(@Valid @RequestBody ProbeRequest request) {
		}

		@GetMapping("/param")
		void param(@RequestParam @Min(1) int count) {
		}

		@GetMapping("/boom")
		void boom() {
			throw new IllegalStateException("secret internals");
		}

	}

}
