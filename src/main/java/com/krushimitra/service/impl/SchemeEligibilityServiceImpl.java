package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.EligibilityStatus;
import com.krushimitra.dto.SchemeEligibilityEvaluationDto;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.GovernmentScheme;
import com.krushimitra.service.SchemeEligibilityService;

@Service
public class SchemeEligibilityServiceImpl implements SchemeEligibilityService {

	public static final String ELIGIBILITY_DISCLAIMER =
			"Informational guidance only — NOT official government eligibility verification or benefit approval. "
					+ "Always verify final criteria and submit applications on the official government portal.";

	@Override
	public SchemeEligibilityEvaluationDto evaluate(
			GovernmentScheme scheme,
			FarmerProfile profile,
			String effectiveState,
			String effectiveDistrict,
			BigDecimal effectiveLandAcres,
			String derivedOwnership,
			List<String> knownCrops) {

		List<String> matched = new ArrayList<>();
		List<String> mismatched = new ArrayList<>();
		List<String> missing = new ArrayList<>();
		int score = 0;

		if (!scheme.isActive()
				|| "ARCHIVED".equalsIgnoreCase(scheme.getSchemeStatus())
				|| "CLOSED".equalsIgnoreCase(scheme.getSchemeStatus())) {
			mismatched.add("Scheme status is currently " + scheme.getSchemeStatus() + ".");
			return buildResult(EligibilityStatus.APPEARS_INELIGIBLE, matched, mismatched, missing, -100);
		}

		if (!scheme.isEligibilityVerified()) {
			return buildResult(
					EligibilityStatus.ELIGIBILITY_NOT_VERIFIED,
					List.of("Official criteria for this entry await verification."),
					List.of(),
					List.of("Check the linked official portal directly for current guidelines."),
					0
			);
		}

		// 1. State applicability
		if ("STATE".equalsIgnoreCase(scheme.getLevel()) && StringUtils.hasText(scheme.getStateName())) {
			if (!StringUtils.hasText(effectiveState)) {
				missing.add("State of residence / farm");
			} else if (effectiveState.trim().equalsIgnoreCase(scheme.getStateName().trim())) {
				matched.add("State matches: " + scheme.getStateName());
				score += "Karnataka".equalsIgnoreCase(scheme.getStateName().trim()) ? 45 : 35;
			} else {
				mismatched.add("Restricted to " + scheme.getStateName()
						+ " (your recorded state is " + effectiveState + ").");
			}
		} else {
			matched.add("Central scheme applicable across India");
			score += 15;
		}

		// 2. District applicability
		if (StringUtils.hasText(scheme.getApplicableDistricts())
				&& !"ALL".equalsIgnoreCase(scheme.getApplicableDistricts().trim())) {
			if (!StringUtils.hasText(effectiveDistrict)) {
				missing.add("District");
			} else if (containsTokenIgnoreCase(scheme.getApplicableDistricts(), effectiveDistrict)) {
				matched.add("District matches: " + effectiveDistrict);
				score += 15;
			} else {
				mismatched.add("Applicable only in selected districts (" + scheme.getApplicableDistricts() + ").");
			}
		}

		// 3. Landholding size check (never infer missing land area)
		String landholdingCategory = profile != null ? profile.getLandholdingCategory() : null;
		if (scheme.getMinLandAcres() != null || scheme.getMaxLandAcres() != null) {
			if (effectiveLandAcres == null || effectiveLandAcres.compareTo(BigDecimal.ZERO) <= 0) {
				if ("LANDLESS_TENANT".equalsIgnoreCase(landholdingCategory)
						&& scheme.getMinLandAcres() != null
						&& scheme.getMinLandAcres().compareTo(BigDecimal.ZERO) > 0) {
					mismatched.add("Requires minimum " + scheme.getMinLandAcres() + " acres of cultivable land.");
				} else {
					missing.add("Farm land area in acres");
				}
			} else {
				if (scheme.getMinLandAcres() != null && effectiveLandAcres.compareTo(scheme.getMinLandAcres()) < 0) {
					mismatched.add("Recorded farm area (" + effectiveLandAcres + " acres) is below minimum "
							+ scheme.getMinLandAcres() + " acres.");
				} else if (scheme.getMaxLandAcres() != null && effectiveLandAcres.compareTo(scheme.getMaxLandAcres()) > 0) {
					mismatched.add("Recorded farm area (" + effectiveLandAcres + " acres) exceeds maximum "
							+ scheme.getMaxLandAcres() + " acres.");
				} else {
					matched.add("Farm area (" + effectiveLandAcres + " acres) is within eligible range");
					score += 15;
				}
			}
		}

		// 4. Land ownership check
		if (Boolean.TRUE.equals(scheme.getRequiresLandOwnership())) {
			String effectiveOwnership = profile != null && StringUtils.hasText(profile.getOwnershipStatus())
					? profile.getOwnershipStatus().trim().toUpperCase(Locale.ROOT)
					: (StringUtils.hasText(derivedOwnership) ? derivedOwnership.trim().toUpperCase(Locale.ROOT) : null);

			if (!StringUtils.hasText(effectiveOwnership)) {
				missing.add("Land ownership status (Owner Cultivator / Tenant)");
			} else if (Set.of("OWNER_CULTIVATOR", "JOINT_OWNER", "OWNED").contains(effectiveOwnership)) {
				matched.add("Land ownership requirement met (" + effectiveOwnership.replace('_', ' ') + ")");
				score += 10;
			} else {
				mismatched.add("Requires land ownership in applicant's name (RTC/Pahani); recorded status is "
						+ effectiveOwnership.replace('_', ' ') + ".");
			}
		}

		// 5. Farming activity check
		if (StringUtils.hasText(scheme.getRequiredFarmingActivities())) {
			String activity = profile != null ? profile.getPrimaryFarmingActivity() : null;
			if (!StringUtils.hasText(activity)) {
				missing.add("Primary farming activity (Crop Farming / Horticulture / Livestock / Dairy)");
			} else if (containsTokenIgnoreCase(scheme.getRequiredFarmingActivities(), activity)) {
				matched.add("Farming activity matches (" + activity.replace('_', ' ') + ")");
				score += 15;
			} else {
				mismatched.add("Targeted at " + scheme.getRequiredFarmingActivities().replace('_', ' ')
						+ " rather than " + activity.replace('_', ' ') + ".");
			}
		}

		// 6. Crop applicability check
		if (StringUtils.hasText(scheme.getEligibleCrops())
				&& !"ALL".equalsIgnoreCase(scheme.getEligibleCrops().trim())) {
			if (knownCrops == null || knownCrops.isEmpty()) {
				missing.add("Crops grown on farm");
			} else {
				boolean anyCropMatches = knownCrops.stream()
						.anyMatch(crop -> containsTokenIgnoreCase(scheme.getEligibleCrops(), crop));
				if (anyCropMatches) {
					matched.add("Eligible crop match found (" + String.join(", ", knownCrops) + ")");
					score += 15;
				} else {
					mismatched.add("Your recorded crops (" + String.join(", ", knownCrops)
							+ ") do not match the listed crop scope (" + scheme.getEligibleCrops() + ").");
				}
			}
		}

		// 7. Irrigation requirement (explicit nullable field only — never assume default false)
		if (scheme.getRequiresIrrigation() != null) {
			Boolean explicitIrr = profile != null ? profile.getIrrigationAvailableExplicit() : null;
			if (explicitIrr == null) {
				missing.add("Irrigation status (Irrigated vs Rainfed)");
			} else if (scheme.getRequiresIrrigation().equals(explicitIrr)) {
				matched.add(explicitIrr
						? "Irrigation / water source requirement met"
						: "Rainfed farming focus matches your farm");
				score += 10;
			} else {
				mismatched.add(Boolean.TRUE.equals(scheme.getRequiresIrrigation())
						? "Requires an existing irrigation/water source."
						: "Targeted primarily at rainfed dryland farms without assured irrigation.");
			}
		}

		// 8. Karnataka FRUITS ID check
		if (scheme.isRequiresFruitsId()) {
			Boolean hasFruits = profile != null ? profile.getHasFruitsId() : null;
			if (hasFruits == null) {
				missing.add("Karnataka FRUITS ID status");
			} else if (Boolean.TRUE.equals(hasFruits)) {
				matched.add("Karnataka FRUITS ID ready");
				score += 10;
			} else {
				missing.add("FRUITS ID registration (mandatory prerequisite on fruits.karnataka.gov.in before applying)");
			}
		}

		// 9. Bank account DBT readiness
		if (scheme.isRequiresBankAccount()) {
			Boolean hasBank = profile != null ? profile.getHasBankAccount() : null;
			if (hasBank == null) {
				missing.add("Aadhaar-seeded bank account confirmation");
			} else if (Boolean.TRUE.equals(hasBank)) {
				matched.add("Bank account ready for DBT");
			} else {
				missing.add("Aadhaar-linked bank account required for DBT transfer");
			}
		}

		if (!mismatched.isEmpty()) {
			return buildResult(EligibilityStatus.APPEARS_INELIGIBLE, matched, mismatched, missing, score - 50);
		}
		if (!missing.isEmpty()) {
			return buildResult(EligibilityStatus.POSSIBLY_ELIGIBLE_MORE_INFO, matched, mismatched, missing, score);
		}
		return buildResult(EligibilityStatus.LIKELY_ELIGIBLE, matched, mismatched, missing, score + 25);
	}

	private boolean containsTokenIgnoreCase(String commaSeparatedList, String target) {
		if (!StringUtils.hasText(commaSeparatedList) || !StringUtils.hasText(target)) {
			return false;
		}
		String normalizedTarget = target.trim().toLowerCase(Locale.ROOT);
		Set<String> tokens = Arrays.stream(commaSeparatedList.split(","))
				.map(s -> s.trim().toLowerCase(Locale.ROOT))
				.filter(s -> !s.isEmpty())
				.collect(Collectors.toSet());
		if (tokens.contains(normalizedTarget)) {
			return true;
		}
		return tokens.stream().anyMatch(tok -> tok.contains(normalizedTarget) || normalizedTarget.contains(tok));
	}

	private SchemeEligibilityEvaluationDto buildResult(
			EligibilityStatus status,
			List<String> matched,
			List<String> mismatched,
			List<String> missing,
			int score) {
		return new SchemeEligibilityEvaluationDto(
				status,
				status.getDisplayLabel(),
				status.getBadgeClass(),
				matched,
				mismatched,
				missing,
				score,
				ELIGIBILITY_DISCLAIMER
		);
	}
}
