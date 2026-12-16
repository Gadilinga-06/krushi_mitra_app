package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AdvisorQueryReplyRequest {

	@NotBlank(message = "Response cannot be empty")
	private String response;

	public String getResponse() { return response; }
	public void setResponse(String response) { this.response = response; }
}
