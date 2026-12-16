package com.krushimitra.utils;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

class SimplePdfReportBuilderTest {

	@Test
	void buildsValidMultiPagePdfDocumentWithXrefAndEof() {
		List<String> rows = java.util.stream.IntStream.rangeClosed(1, 65)
				.mapToObj(i -> "2026-12-01 | EXPENSE | SEEDS | INR " + (i * 100) + " | Plot (" + i + ")")
				.toList();

		byte[] pdf = SimplePdfReportBuilder.buildTextReport("Krushi Mitra Finance Report", rows);
		String ascii = new String(pdf, StandardCharsets.US_ASCII);

		assertThat(ascii).startsWith("%PDF-1.4\n");
		assertThat(ascii).contains("/Type /Catalog");
		assertThat(ascii).contains("/Count 2");
		assertThat(ascii).contains("xref");
		assertThat(ascii).contains("startxref");
		assertThat(ascii).endsWith("%%EOF\n");
	}
}
