package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AdvisorQueryCreateRequest {

	@NotBlank(message = "Subject is required")
	@Size(max = 200)
	private String subject;

	@NotBlank(message = "Please describe your farming question")
	private String question;

	private Long cropId;

	public String getSubject() { return subject; }
	public void setSubject(String subject) { this.subject = subject; }
	public String getQuestion() { return question; }
	public void setQuestion(String question) { this.question = question; }
	public Long getCropId() { return cropId; }
	public void setCropId(Long cropId) { this.cropId = cropId; }
}
