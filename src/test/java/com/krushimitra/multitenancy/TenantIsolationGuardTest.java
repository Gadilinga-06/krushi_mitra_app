package com.krushimitra.multitenancy;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.krushimitra.entity.User;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.exception.UnauthorizedAccessException;

class TenantIsolationGuardTest {

	private final TenantIsolationGuard guard = new TenantIsolationGuard();

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void blocksCrossTenantEntityAccess() {
		TenantContext.setTenantId(1L);
		User otherTenantUser = new User();
		otherTenantUser.setTenantId(2L);

		assertThrows(TenantIsolationException.class, () -> guard.assertSameTenant(otherTenantUser));
	}

	@Test
	void allowsSameTenantAccess() {
		TenantContext.setTenantId(1L);
		User sameTenantUser = new User();
		sameTenantUser.setTenantId(1L);

		assertDoesNotThrow(() -> guard.assertSameTenant(sameTenantUser));
	}

	@Test
	void blocksMissingTenantContext() {
		TenantContext.clear();
		assertThrows(TenantIsolationException.class, guard::requireCurrentTenantId);
	}

	@Test
	void blocksIdorOwnershipViolationForNonAdmin() {
		assertThrows(UnauthorizedAccessException.class, () -> guard.assertOwnerOrAdmin(101L, 202L, false));
		assertDoesNotThrow(() -> guard.assertOwnerOrAdmin(101L, 101L, false));
		assertDoesNotThrow(() -> guard.assertOwnerOrAdmin(101L, 999L, true));
	}
}
