package com.krushimitra.service;

import java.math.BigDecimal;
import java.util.List;

import com.krushimitra.dto.SchemeEligibilityEvaluationDto;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.GovernmentScheme;

public interface SchemeEligibilityService {

	SchemeEligibilityEvaluationDto evaluate(
			GovernmentScheme scheme,
			FarmerProfile profile,
			String effectiveState,
			String effectiveDistrict,
			BigDecimal effectiveLandAcres,
			String derivedOwnership,
			List<String> knownCrops
	);
}
