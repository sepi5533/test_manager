package com.testmanager.analyzer.api;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.testmanager.analyzer.common.AnalyzerException;
import com.testmanager.analyzer.common.ErrorCode;
import com.testmanager.analyzer.ontology.RiskSheetService;

/** The risk table workbook of a system (system management › 리스크 기준표): what is in force, a new workbook, export, putting one in. */
@RestController
@RequestMapping("/api/v1/systems/{code}/risk-sheet")
public class RiskSheetController {

    private final RiskSheetService sheets;

    public RiskSheetController(RiskSheetService sheets) {
        this.sheets = sheets;
    }

    @GetMapping
    public Map<String, Object> info(@PathVariable String code) {
        return sheets.info(code);
    }

    /** A workbook to fill in, with every transaction or as many as size; nothing is stored. */
    @GetMapping("/draft.xlsx")
    public ResponseEntity<byte[]> draft(@PathVariable String code, @RequestParam(required = false) Integer size) {
        return xlsx("리스크기준표_" + code + "_기초문서.xlsx", sheets.draft(code, size));
    }

    /** The workbook in use. */
    @GetMapping("/document.xlsx")
    public ResponseEntity<byte[]> document(@PathVariable String code) throws IOException {
        Path file = sheets.document(code);
        return xlsx(file.getFileName().toString(), Files.readAllBytes(file));
    }

    /** What putting the workbook in would change. */
    @PostMapping("/preview")
    public Map<String, Object> preview(@PathVariable String code, @RequestPart("file") MultipartFile file) throws IOException {
        return sheets.preview(code, bytes(file));
    }

    @PostMapping
    public Map<String, Object> replace(@PathVariable String code, @RequestPart("file") MultipartFile file, @RequestHeader(value = "X-User", required = false) String user) throws IOException {
        return sheets.replace(code, bytes(file), file.getOriginalFilename(), user);
    }

    private static byte[] bytes(MultipartFile file) throws IOException {
        if (file.getSize() > 20L * 1024 * 1024) {
            throw new AnalyzerException(ErrorCode.API_001, "파일은 20MB 이하만 올릴 수 있습니다");
        }
        return file.getBytes();
    }

    private static ResponseEntity<byte[]> xlsx(String name, byte[] body) {
        return ResponseEntity.ok().header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header("Content-Disposition", "attachment; filename=\"risk-sheet.xlsx\"; filename*=UTF-8''" + URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20")).body(body);
    }
}
