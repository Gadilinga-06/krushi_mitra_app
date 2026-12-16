package com.krushimitra.mapper;

import org.springframework.stereotype.Component;

import com.krushimitra.dto.AdvisorApprovalDto;
import com.krushimitra.entity.AdvisorProfile;

@Component
public class AdvisorMapper {

	public AdvisorApprovalDto toApprovalDto(AdvisorProfile profile) {
		return new AdvisorApprovalDto(
				profile.getId(),
				profile.getUser().getId(),
				profile.getUser().getFullName(),
				profile.getUser().getEmail(),
				profile.getQualification(),
				profile.getSpecialization(),
				profile.getExperienceYears(),
				profile.getDistrict(),
				profile.getState(),
				profile.getUser().isEmailVerified(),
				profile.getApprovalStatus().name(),
				profile.getCreatedAt()
		);
	}
}
