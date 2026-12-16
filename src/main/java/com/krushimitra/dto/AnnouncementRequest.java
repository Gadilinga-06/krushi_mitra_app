package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AnnouncementRequest {

	@NotBlank(message = "English title is required")
	@Size(max = 200)
	private String titleEn;

	@Size(max = 200)
	private String titleKn;

	@NotBlank(message = "English message is required")
	private String bodyEn;

	private String bodyKn;

	@NotBlank
	private String priority = "NORMAL";

	public String getTitleEn() { return titleEn; }
	public void setTitleEn(String titleEn) { this.titleEn = titleEn; }
	public String getTitleKn() { return titleKn; }
	public void setTitleKn(String titleKn) { this.titleKn = titleKn; }
	public String getBodyEn() { return bodyEn; }
	public void setBodyEn(String bodyEn) { this.bodyEn = bodyEn; }
	public String getBodyKn() { return bodyKn; }
	public void setBodyKn(String bodyKn) { this.bodyKn = bodyKn; }
	public String getPriority() { return priority; }
	public void setPriority(String priority) { this.priority = priority; }
}
