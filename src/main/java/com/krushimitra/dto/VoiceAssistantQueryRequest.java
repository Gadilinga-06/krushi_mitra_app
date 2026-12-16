package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class VoiceAssistantQueryRequest {

	@NotBlank(message = "Please speak or type your farming question")
	@Size(max = 1000, message = "Question cannot exceed 1000 characters")
	private String queryText;

	@Size(max = 16)
	private String languageCode = "kn-IN";

	public String getQueryText() { return queryText; }
	public void setQueryText(String queryText) { this.queryText = queryText; }
	public String getLanguageCode() { return languageCode; }
	public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }
}
