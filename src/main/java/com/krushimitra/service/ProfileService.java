package com.krushimitra.service;

import com.krushimitra.dto.AdvisorProfileDto;
import com.krushimitra.dto.AdvisorProfileUpdateRequest;
import com.krushimitra.dto.ChangePasswordRequest;
import com.krushimitra.dto.FarmerProfileDto;
import com.krushimitra.dto.FarmerProfileUpdateRequest;

/**
 * Self-service account, profile, and password management for Farmers and Advisors.
 */
public interface ProfileService {

	FarmerProfileDto getFarmerProfile(Long farmerId);

	FarmerProfileDto updateFarmerProfile(Long farmerId, FarmerProfileUpdateRequest request);

	AdvisorProfileDto getAdvisorProfile(Long advisorId);

	AdvisorProfileDto updateAdvisorProfile(Long advisorId, AdvisorProfileUpdateRequest request);

	void changePassword(Long userId, String actorRole, ChangePasswordRequest request);
}
