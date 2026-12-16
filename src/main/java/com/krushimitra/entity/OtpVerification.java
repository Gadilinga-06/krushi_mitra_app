package com.krushimitra.entity;

import java.time.Instant;

import com.krushimitra.constants.OtpPurpose;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Hashed single-use OTP verification record with expiry and attempt tracking.
 */
@Entity
@Table(name = "otp_verifications")
public class OtpVerification extends TenantAwareEntity {

	@Column(name = "mobile_number", nullable = false, length = 20)
	private String mobileNumber;

	@Column(name = "otp_hash", nullable = false, length = 255)
	private String otpHash;

	@Enumerated(EnumType.STRING)
	@Column(name = "purpose", nullable = false, length = 40)
	private OtpPurpose purpose = OtpPurpose.LOGIN;

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@Column(name = "attempt_count", nullable = false)
	private int attemptCount = 0;

	@Column(name = "verified", nullable = false)
	private boolean verified = false;

	public String getMobileNumber() {
		return mobileNumber;
	}

	public void setMobileNumber(String mobileNumber) {
		this.mobileNumber = mobileNumber;
	}

	public String getOtpHash() {
		return otpHash;
	}

	public void setOtpHash(String otpHash) {
		this.otpHash = otpHash;
	}

	public OtpPurpose getPurpose() {
		return purpose;
	}

	public void setPurpose(OtpPurpose purpose) {
		this.purpose = purpose;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(Instant expiresAt) {
		this.expiresAt = expiresAt;
	}

	public int getAttemptCount() {
		return attemptCount;
	}

	public void setAttemptCount(int attemptCount) {
		this.attemptCount = attemptCount;
	}

	public boolean isVerified() {
		return verified;
	}

	public void setVerified(boolean verified) {
		this.verified = verified;
	}
}
