package com.krushimitra.integration;

/**
 * Transactional email delivery gateway for verification and password reset links.
 */
public interface EmailGateway {

	void sendEmail(String to, String subject, String htmlBody);
}
