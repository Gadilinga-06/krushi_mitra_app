package com.krushimitra.dto;

import java.math.BigDecimal;

public record DiseaseDiagnosisCandidate(
		String name,
		BigDecimal confidencePercent,
		String description,
		boolean healthy
) {
}
