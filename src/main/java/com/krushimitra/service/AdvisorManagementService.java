package com.krushimitra.service;

import java.util.List;

import com.krushimitra.dto.AdvisorApprovalDto;

public interface AdvisorManagementService {

	List<AdvisorApprovalDto> getPendingAdvisors();

	List<AdvisorApprovalDto> getAllAdvisors();

	AdvisorApprovalDto approveAdvisor(Long advisorProfileId, Long adminUserId);

	default AdvisorApprovalDto approveAdvisor(Long advisorProfileId, Long adminUserId, boolean confirmUnverifiedEmail) {
		return approveAdvisor(advisorProfileId, adminUserId);
	}

	AdvisorApprovalDto rejectAdvisor(Long advisorProfileId, Long adminUserId);
}
