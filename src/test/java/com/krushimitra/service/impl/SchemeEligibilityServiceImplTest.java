package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.krushimitra.constants.EligibilityStatus;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.GovernmentScheme;

class SchemeEligibilityServiceImplTest {

	private SchemeEligibilityServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new SchemeEligibilityServiceImpl();
	}

	@Test
	void evaluatesLikelyEligibleWhenAllCriteriaMatch() {
		GovernmentScheme krishiBhagya = createKarnatakaKrishiBhagyaScheme();
		FarmerProfile profile = new FarmerProfile();
		profile.setState("Karnataka");
		profile.setDistrict("Mandya");
		profile.setOwnershipStatus("OWNER_CULTIVATOR");
		profile.setPrimaryFarmingActivity("CROP_FARMING");
		profile.setIrrigationAvailableExplicit(false);
		profile.setHasFruitsId(true);
		profile.setHasBankAccount(true);

		var result = service.evaluate(
				krishiBhagya, profile, "Karnataka", "Mandya",
				new BigDecimal("2.50"), "OWNED", List.of("Ragi"));

		assertEquals(EligibilityStatus.LIKELY_ELIGIBLE, result.status());
		assertTrue(result.mismatchReasons().isEmpty());
		assertTrue(result.missingInformation().isEmpty());
		assertTrue(result.disclaimer().contains("NOT official government eligibility verification"));
	}

	@Test
	void returnsPossiblyEligibleMoreInfoWithoutInferringMissingFields() {
		GovernmentScheme krishiBhagya = createKarnatakaKrishiBhagyaScheme();
		FarmerProfile sparseProfile = new FarmerProfile();
		sparseProfile.setState("Karnataka");
		// irrigationAvailableExplicit, ownershipStatus, hasFruitsId, hasBankAccount, activity are all null

		var result = service.evaluate(
				krishiBhagya, sparseProfile, "Karnataka", null,
				new BigDecimal("1.50"), null, List.of());

		assertEquals(EligibilityStatus.POSSIBLY_ELIGIBLE_MORE_INFO, result.status());
		assertTrue(result.missingInformation().stream().anyMatch(m -> m.contains("Irrigation")));
		assertTrue(result.missingInformation().stream().anyMatch(m -> m.contains("FRUITS ID")));
	}

	@Test
	void returnsAppearsIneligibleOnStateOrIrrigationOrLandMismatch() {
		GovernmentScheme krishiBhagya = createKarnatakaKrishiBhagyaScheme();
		FarmerProfile maharashtraFarmer = new FarmerProfile();
		maharashtraFarmer.setState("Maharashtra");
		maharashtraFarmer.setOwnershipStatus("OWNER_CULTIVATOR");
		maharashtraFarmer.setPrimaryFarmingActivity("CROP_FARMING");
		maharashtraFarmer.setIrrigationAvailableExplicit(true);
		maharashtraFarmer.setHasFruitsId(false);
		maharashtraFarmer.setHasBankAccount(true);

		var result = service.evaluate(
				krishiBhagya, maharashtraFarmer, "Maharashtra", "Pune",
				new BigDecimal("0.10"), "OWNED", List.of("Sugarcane"));

		assertEquals(EligibilityStatus.APPEARS_INELIGIBLE, result.status());
		assertTrue(result.mismatchReasons().stream().anyMatch(m -> m.contains("Karnataka")));
		assertTrue(result.mismatchReasons().stream().anyMatch(m -> m.contains("rainfed")));
		assertTrue(result.mismatchReasons().stream().anyMatch(m -> m.contains("below minimum")));
	}

	@Test
	void returnsEligibilityNotVerifiedWhenFlagIsFalse() {
		GovernmentScheme unverified = createKarnatakaKrishiBhagyaScheme();
		unverified.setEligibilityVerified(false);

		var result = service.evaluate(
				unverified, new FarmerProfile(), "Karnataka", "Mandya",
				new BigDecimal("3.0"), "OWNED", List.of("Ragi"));

		assertEquals(EligibilityStatus.ELIGIBILITY_NOT_VERIFIED, result.status());
	}

	private GovernmentScheme createKarnatakaKrishiBhagyaScheme() {
		GovernmentScheme s = new GovernmentScheme();
		s.setId(1L);
		s.setTitleEn("Karnataka Krishi Bhagya");
		s.setLevel("STATE");
		s.setStateName("Karnataka");
		s.setMinLandAcres(new BigDecimal("0.25"));
		s.setRequiresLandOwnership(true);
		s.setRequiresIrrigation(false);
		s.setRequiredFarmingActivities("CROP_FARMING,HORTICULTURE");
		s.setRequiresFruitsId(true);
		s.setRequiresBankAccount(true);
		s.setSchemeStatus("ACTIVE");
		s.setEligibilityVerified(true);
		s.setActive(true);
		return s;
	}
}
