package com.salon.appointment_api.identity.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

/** Looks up the one owner account from configuration. Replaced by a table lookup with backlog 0.1. */
class ConfiguredOwnerDetailsService implements UserDetailsService {

	private static final Logger log = LoggerFactory.getLogger(ConfiguredOwnerDetailsService.class);

	static final String OWNER_ROLE = "OWNER";

	private final OwnerAccountProperties owner;

	ConfiguredOwnerDetailsService(OwnerAccountProperties owner) {
		this.owner = owner;
		if (!owner.isConfigured()) {
			log.warn("No owner account configured (SALON_OWNER_PHONE / SALON_OWNER_PASSWORD_HASH); "
					+ "every login will fail. See appointment-api/CLAUDE.md.");
		}
	}

	@Override
	public UserDetails loadUserByUsername(String phone) {
		if (!owner.isConfigured() || !PhoneNumbers.normalize(owner.phone()).equals(PhoneNumbers.normalize(phone))) {
			throw new UsernameNotFoundException("Unknown owner");
		}
		return User.withUsername(PhoneNumbers.normalize(owner.phone()))
			.password(owner.passwordHash())
			.roles(OWNER_ROLE)
			.build();
	}

}
