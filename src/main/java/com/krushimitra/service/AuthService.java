package com.krushimitra.service;

import com.krushimitra.dto.AdvisorRegisterRequest;
import com.krushimitra.dto.AuthLoginRequest;
import com.krushimitra.dto.AuthTokenResponse;
import com.krushimitra.dto.FarmerRegisterRequest;
import com.krushimitra.dto.ForgotPasswordRequest;
import com.krushimitra.dto.ResetPasswordRequest;
import com.krushimitra.dto.UserSummaryDto;
import com.krushimitra.security.CustomUserPrincipal;

public interface AuthService {

	UserSummaryDto registerFarmer(FarmerRegisterRequest request);

	AuthTokenResponse issueJwtForPrincipal(CustomUserPrincipal principal);

	AuthTokenResponse loginWithEmailAndPassword(AuthLoginRequest request);

	UserSummaryDto registerAdvisor(AdvisorRegisterRequest request);

	void verifyEmailToken(String rawToken);

	void requestPasswordReset(ForgotPasswordRequest request);

	void resetPassword(ResetPasswordRequest request);
}
