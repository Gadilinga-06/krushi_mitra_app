package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AdvisorArticleRequest {

	@NotBlank(message = "Article title is required")
	@Size(max = 200)
	private String title;

	@NotBlank(message = "Category is required")
	@Size(max = 80)
	private String category;

	@NotBlank
	private String languageCode = "kn";

	@Size(max = 500)
	private String summary;

	@NotBlank(message = "Article content is required")
	private String content;

	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public String getLanguageCode() { return languageCode; }
	public void setLanguageCode(String languageCode) { this.languageCode = languageCode; }
	public String getSummary() { return summary; }
	public void setSummary(String summary) { this.summary = summary; }
	public String getContent() { return content; }
	public void setContent(String content) { this.content = content; }
}
