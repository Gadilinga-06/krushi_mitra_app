package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class VoiceAssistantActionConfirmRequest {

	@NotBlank(message = "Action type is required")
	@Size(max = 60)
	private String actionType;

	private Long targetId;

	@Size(max = 1000)
	private String payloadText;

	@Size(max = 16)
	private String languageCode = "en-IN";

	private boolean confirmed = false;

	public String getActionType() { return actionType; }
	public void setActionType(String actionType) { this.actionType = actionType; }
	public Long getTargetId() { return targetId; }
	public void setTargetId(Long targetId) { this.targetId = targetId; }
	public String getPayloadText() { return payloadText; }
	public void setPayloadText(String payloadText) { this.payloadText = payloadText; }
	public String getLanguageCode() { return languageCode; }
	public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }
	public boolean isConfirmed() { return confirmed; }
	public void setConfirmed(boolean confirmed) { this.confirmed = confirmed; }
}
