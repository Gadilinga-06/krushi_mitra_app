package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "farmer_scheme_documents")
public class FarmerSchemeDocument extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "application_id")
	private FarmerSchemeApplication application;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "scheme_id")
	private GovernmentScheme scheme;

	@Column(name = "document_type", nullable = false, length = 50)
	private String documentType;

	@Column(name = "document_label", nullable = false, length = 160)
	private String documentLabel;

	@Column(name = "original_filename", nullable = false, length = 200)
	private String originalFilename;

	@Column(name = "content_type", nullable = false, length = 100)
	private String contentType;

	@Column(name = "file_size_bytes", nullable = false)
	private long fileSizeBytes;

	@Column(name = "storage_key", nullable = false, length = 500)
	private String storageKey;

	@Column(name = "encrypted", nullable = false)
	private boolean encrypted = true;

	@Column(name = "encryption_iv", length = 64)
	private String encryptionIv;

	public User getFarmer() { return farmer; }
	public void setFarmer(User farmer) { this.farmer = farmer; }
	public FarmerSchemeApplication getApplication() { return application; }
	public void setApplication(FarmerSchemeApplication application) { this.application = application; }
	public GovernmentScheme getScheme() { return scheme; }
	public void setScheme(GovernmentScheme scheme) { this.scheme = scheme; }
	public String getDocumentType() { return documentType; }
	public void setDocumentType(String documentType) { this.documentType = documentType; }
	public String getDocumentLabel() { return documentLabel; }
	public void setDocumentLabel(String documentLabel) { this.documentLabel = documentLabel; }
	public String getOriginalFilename() { return originalFilename; }
	public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
	public String getContentType() { return contentType; }
	public void setContentType(String contentType) { this.contentType = contentType; }
	public long getFileSizeBytes() { return fileSizeBytes; }
	public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
	public String getStorageKey() { return storageKey; }
	public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
	public boolean isEncrypted() { return encrypted; }
	public void setEncrypted(boolean encrypted) { this.encrypted = encrypted; }
	public String getEncryptionIv() { return encryptionIv; }
	public void setEncryptionIv(String encryptionIv) { this.encryptionIv = encryptionIv; }
}
