package com.krushimitra.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.exception.BusinessValidationException;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

/**
 * SMTP email delivery using Spring Mail with strict configuration enforcement in production.
 */
@Component
public class SmtpEmailGateway implements EmailGateway {

	private static final Logger log = LoggerFactory.getLogger(SmtpEmailGateway.class);

	private final JavaMailSender mailSender;
	private final Environment environment;
	private final String mailUsername;

	public SmtpEmailGateway(
			JavaMailSender mailSender,
			Environment environment,
			@Value("${spring.mail.username:}") String mailUsername) {
		this.mailSender = mailSender;
		this.environment = environment;
		this.mailUsername = mailUsername;
	}

	@Override
	public void sendEmail(String to, String subject, String htmlBody) {
		if (!StringUtils.hasText(mailUsername)) {
			if (environment.acceptsProfiles(Profiles.of("dev", "test"))) {
				log.info("[DEV-ONLY EMAIL] To: {} | Subject: {} | Body: {}", to, subject, htmlBody);
				return;
			}
			throw new BusinessValidationException("Email service is not configured.");
		}

		try {
			MimeMessage message = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
			helper.setFrom(mailUsername);
			helper.setTo(to);
			helper.setSubject(subject);
			helper.setText(htmlBody, true);
			mailSender.send(message);
		} catch (MessagingException ex) {
			throw new BusinessValidationException("Unable to send email at the moment. Please try again later.");
		}
	}
}
