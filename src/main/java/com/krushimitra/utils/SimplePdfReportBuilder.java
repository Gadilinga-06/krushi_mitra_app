package com.krushimitra.utils;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight zero-dependency PDF 1.4 report builder using Type1 Helvetica fonts.
 * Produces standards-compliant PDFs with accurate xref byte offsets.
 */
public final class SimplePdfReportBuilder {

	private static final int PAGE_WIDTH = 595;
	private static final int PAGE_HEIGHT = 842;
	private static final int MARGIN_LEFT = 45;
	private static final int TOP_Y = 790;
	private static final int LINE_HEIGHT = 14;
	private static final int LINES_PER_PAGE = 48;

	private SimplePdfReportBuilder() {
	}

	public static byte[] buildTextReport(String title, List<String> lines) {
		List<String> allLines = new ArrayList<>();
		if (title != null && !title.isBlank()) {
			allLines.add(title.trim());
			allLines.add("====================================================================");
		}
		if (lines != null) {
			for (String line : lines) {
				allLines.addAll(wrapLine(line == null ? "" : line, 92));
			}
		}
		if (allLines.isEmpty()) {
			allLines.add("No records available.");
		}

		List<List<String>> pages = new ArrayList<>();
		for (int i = 0; i < allLines.size(); i += LINES_PER_PAGE) {
			pages.add(allLines.subList(i, Math.min(allLines.size(), i + LINES_PER_PAGE)));
		}

		// Object numbers:
		// 1: Catalog, 2: Pages, 3: Font F1 (Helvetica), 4: Font F2 (Helvetica-Bold)
		// Per page i (0..N-1): pageObj = 5 + 2*i, contentObj = 6 + 2*i
		int totalObjects = 4 + pages.size() * 2;
		List<byte[]> objectBodies = new ArrayList<>(totalObjects);

		StringBuilder kids = new StringBuilder();
		for (int i = 0; i < pages.size(); i++) {
			kids.append(5 + i * 2).append(" 0 R ");
		}

		objectBodies.add("<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.US_ASCII));
		objectBodies.add(("<< /Type /Pages /Kids [ " + kids + "] /Count " + pages.size() + " >>")
				.getBytes(StandardCharsets.US_ASCII));
		objectBodies.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>".getBytes(StandardCharsets.US_ASCII));
		objectBodies.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>".getBytes(StandardCharsets.US_ASCII));

		for (int i = 0; i < pages.size(); i++) {
			int pageObjNum = 5 + i * 2;
			int contentObjNum = pageObjNum + 1;
			String pageDict = "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + PAGE_WIDTH + " " + PAGE_HEIGHT
					+ "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contentObjNum + " 0 R >>";
			objectBodies.add(pageDict.getBytes(StandardCharsets.US_ASCII));

			byte[] streamBytes = buildPageContentStream(pages.get(i), i == 0 && title != null && !title.isBlank());
			String contentHeader = "<< /Length " + streamBytes.length + " >>\nstream\n";
			String contentFooter = "\nendstream";
			ByteArrayOutputStream contentObj = new ByteArrayOutputStream();
			contentObj.writeBytes(contentHeader.getBytes(StandardCharsets.US_ASCII));
			contentObj.writeBytes(streamBytes);
			contentObj.writeBytes(contentFooter.getBytes(StandardCharsets.US_ASCII));
			objectBodies.add(contentObj.toByteArray());
		}

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		out.writeBytes("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));

		int[] offsets = new int[totalObjects + 1];
		for (int i = 0; i < totalObjects; i++) {
			offsets[i + 1] = out.size();
			out.writeBytes(((i + 1) + " 0 obj\n").getBytes(StandardCharsets.US_ASCII));
			out.writeBytes(objectBodies.get(i));
			out.writeBytes("\nendobj\n".getBytes(StandardCharsets.US_ASCII));
		}

		int xrefStart = out.size();
		StringBuilder xref = new StringBuilder();
		xref.append("xref\n0 ").append(totalObjects + 1).append("\n");
		xref.append("0000000000 65535 f \n");
		for (int i = 1; i <= totalObjects; i++) {
			xref.append(String.format("%010d 00000 n \n", offsets[i]));
		}
		xref.append("trailer\n<< /Size ").append(totalObjects + 1).append(" /Root 1 0 R >>\n");
		xref.append("startxref\n").append(xrefStart).append("\n%%EOF\n");
		out.writeBytes(xref.toString().getBytes(StandardCharsets.US_ASCII));
		return out.toByteArray();
	}

	private static byte[] buildPageContentStream(List<String> pageLines, boolean boldFirstLine) {
		StringBuilder sb = new StringBuilder();
		sb.append("BT\n");
		int y = TOP_Y;
		for (int idx = 0; idx < pageLines.size(); idx++) {
			boolean bold = boldFirstLine && idx == 0;
			sb.append(bold ? "/F2 13 Tf\n" : "/F1 9.5 Tf\n");
			sb.append("1 0 0 1 ").append(MARGIN_LEFT).append(' ').append(y).append(" Tm\n");
			sb.append('(').append(escapePdfText(pageLines.get(idx))).append(") Tj\n");
			y -= bold ? 18 : LINE_HEIGHT;
		}
		sb.append("ET");
		return sb.toString().getBytes(StandardCharsets.US_ASCII);
	}

	private static List<String> wrapLine(String line, int maxWidth) {
		String sanitized = toAsciiSafe(line);
		if (sanitized.length() <= maxWidth) {
			return List.of(sanitized);
		}
		List<String> wrapped = new ArrayList<>();
		int pos = 0;
		while (pos < sanitized.length()) {
			int end = Math.min(sanitized.length(), pos + maxWidth);
			wrapped.add(sanitized.substring(pos, end));
			pos = end;
		}
		return wrapped;
	}

	private static String toAsciiSafe(String input) {
		String replaced = input.replace("₹", "INR ");
		StringBuilder sb = new StringBuilder(replaced.length());
		for (int i = 0; i < replaced.length(); i++) {
			char c = replaced.charAt(i);
			if (c >= 32 && c <= 126) {
				sb.append(c);
			} else if (c == '\t') {
				sb.append("  ");
			} else {
				sb.append(' ');
			}
		}
		return sb.toString();
	}

	private static String escapePdfText(String s) {
		return s.replace("\\", "\\\\")
				.replace("(", "\\(")
				.replace(")", "\\)");
	}
}
