package com.testmanager.analyzer.system.doc;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Plain text of an uploaded document (TB_SYS_DOC.CONTENT_TEXT): text files as UTF-8 (else MS949), DOCX paragraphs
 * from word/document.xml, PDF through PDFBox. Text is capped; the original file stays on disk.
 */
public final class DocText {

    public static final int MAX_CHARS = 2_000_000;
    private static final long MAX_UNZIPPED = 50L * 1024 * 1024;

    private DocText() {
    }

    public static String extract(byte[] bytes, String fileName) throws IOException {
        String ext = ext(fileName);
        String text = switch (ext) {
            case "pdf" -> pdf(bytes);
            case "docx" -> docx(bytes);
            case "txt", "md", "csv", "tsv", "sql", "json", "xml", "" -> decode(bytes);
            default -> throw new IllegalArgumentException("지원하지 않는 파일 형식입니다: ." + ext + " (txt·md·csv·docx·pdf)");
        };
        text = text.replace("\r\n", "\n").replace('\u0000', ' ');
        return text.length() > MAX_CHARS ? text.substring(0, MAX_CHARS) : text;
    }

    public static String ext(String fileName) {
        if (fileName == null) {
            return "";
        }
        int i = fileName.lastIndexOf('.');
        return i < 0 ? "" : fileName.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    /** UTF-8 (BOM dropped) when it decodes cleanly, else MS949. */
    public static String decode(byte[] b) {
        try {
            String s = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(b)).toString();
            return s.startsWith("﻿") ? s.substring(1) : s;
        } catch (CharacterCodingException e) {
            return new String(b, Charset.forName("MS949"));
        }
    }

    static String pdf(byte[] b) throws IOException {
        try (PDDocument d = Loader.loadPDF(b)) {
            PDFTextStripper s = new PDFTextStripper();
            s.setSortByPosition(false);
            return s.getText(d);
        }
    }

    /** Paragraphs and table cells of word/document.xml, one paragraph per line. */
    static String docx(byte[] b) throws IOException {
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(b))) {
            ZipEntry e;
            while ((e = z.getNextEntry()) != null) {
                if ("word/document.xml".equals(e.getName())) {
                    byte[] xml = z.readNBytes((int) Math.min(MAX_UNZIPPED, Integer.MAX_VALUE - 8));
                    return docxXml(new String(xml, StandardCharsets.UTF_8));
                }
            }
        }
        throw new IllegalArgumentException("DOCX 본문(word/document.xml)이 없습니다");
    }

    static String docxXml(String xml) {
        String s = xml.replaceAll("</w:p>", "\n").replaceAll("<w:tab/>", "\t").replaceAll("</w:tc>", " | ").replaceAll("<w:br[^>]*/>", "\n")
                .replaceAll("<[^>]+>", "");
        return s.replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&");
    }
}
