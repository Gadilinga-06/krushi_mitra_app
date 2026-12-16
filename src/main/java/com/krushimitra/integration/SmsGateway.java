package com.krushimitra.integration;

/**
 * Abstraction for sending SMS messages (alerts and notifications) via a configured provider.
 */
public interface SmsGateway {

	void sendSms(String mobileNumber, String message);

	default void sendOtp(String mobileNumber, String otp, int expiryMinutes) {
		sendSms(mobileNumber, "Your Krushi Mitra OTP is " + otp + ". Valid for " + expiryMinutes + " minutes.");
	}
}
