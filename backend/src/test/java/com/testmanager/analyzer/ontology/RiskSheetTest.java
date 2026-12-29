package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.RiskSheetService.Decided;
import com.testmanager.analyzer.ontology.RiskSheetService.Flow;

class RiskSheetTest {

    /** The workbook as it is laid out, small; edit it, then {@link #bytes()}. */
    static class Book {
        final Map<String, List<List<Object>>> sheets = new LinkedHashMap<>();

        Book() {
            sheets.put("평가표", rows(List.of("거래별 평가표"), List.of(), List.of("번호", "메뉴", "거래", "하는 일", "영향도 *", "판단 이유 *"), List.of("예시", "", "", "", "보통", "예"),
                    List.of(1, "", "", "", "높음", "금액이 틀림"), List.of(2, "", "", "", "", "모름"), List.of(3, "", "", "", "낮음", "")));
            sheets.put("기능 복잡도 가중치", rows(List.of("기능 복잡도 가중치"), List.of("1. 항목과 가중치"),
                    List.of("번호", "항목", "재는 것", "1점 (이상)", "2점 (이상)", "3점 (이상)", "제안 가중치", "적용 가중치"),
                    List.of(1, "분기 수", "", 10, 20, 40, 25, 25), List.of(2, "메서드 수", "", 10, 16, 25, 15, 15), List.of(3, "SQL 복잡도", "", 10, 16, 25, 15, 15),
                    List.of(4, "SQL 수", "", 2, 5, 10, 15, 15), List.of(5, "변경하는 테이블 수", "", 1, 2, 4, 20, 20), List.of(6, "판단 불가 호출 수", "", 1, 2, 3, 10, 10),
                    List.of("", "합계", "", "", "", "", 100, 100), List.of(), List.of("번호", "등급", "뜻", "", "", "", "제안 점수", "적용 점수"),
                    List.of(1, "높음", "", "", "", "", 60, 60), List.of(2, "보통", "", "", "", "", 30, 30), List.of(3, "낮음", "보통 미만")));
            sheets.put("비교", rows(List.of("", "리스크 매트릭스: 영향도(세로)"), List.of("", "", "높음", "보통", "낮음"), List.of("", "높음", "H", "H", "M"), List.of("", "보통", "H", "M", "L"),
                    List.of("", "낮음", "M", "L", "L"), List.of(), List.of("번호", "거래", "호출 주소"), List.of(1, "", "POST /a/save\n/a/{id}/save"), List.of(2, "", "GET /b"), List.of(3, "", "GET /c")));
        }

        @SafeVarargs
        private static List<List<Object>> rows(List<?>... r) {
            List<List<Object>> l = new ArrayList<>();
            for (List<?> x : r) {
                l.add(new ArrayList<>(x));
            }
            return l;
        }

        Book set(String sheet, int row, int column, Object value) {
            sheets.get(sheet).get(row - 1).set(column - 1, value);
            return this;
        }

        byte[] bytes() throws IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (ZipOutputStream z = new ZipOutputStream(out)) {
                StringBuilder book = new StringBuilder("<workbook xmlns:r=\"http://r\"><sheets>");
                StringBuilder rels = new StringBuilder("<Relationships>");
                int n = 0;
                for (Map.Entry<String, List<List<Object>>> s : sheets.entrySet()) {
                    n++;
                    book.append("<sheet name=\"" + s.getKey() + "\" sheetId=\"" + n + "\" r:id=\"rId" + n + "\"/>");
                    rels.append("<Relationship Id=\"rId" + n + "\" Target=\"worksheets/sheet" + n + ".xml\"/>");
                    StringBuilder x = new StringBuilder("<worksheet><sheetData>");
                    for (int r = 0; r < s.getValue().size(); r++) {
                        x.append("<row>");
                        for (int c = 0; c < s.getValue().get(r).size(); c++) {
                            Object v = s.getValue().get(r).get(c);
                            String at = "<c r=\"" + (char) ('A' + c) + (r + 1) + "\"";
                            x.append(v instanceof Number ? at + "><f>1+1</f><v>" + v + "</v></c>"
                                    : "".equals(v) ? at + "/>" : at + " t=\"inlineStr\"><is><r><t>" + v + "</t></r><rPh><t>x</t></rPh></is></c>");
                        }
                        x.append("</row>");
                    }
                    put(z, "xl/worksheets/sheet" + n + ".xml", x + "</sheetData></worksheet>");
                }
                put(z, "xl/workbook.xml", book + "</sheets></workbook>");
                put(z, "xl/_rels/workbook.xml.rels", rels + "</Relationships>");
            }
            return out.toByteArray();
        }

        private static void put(ZipOutputStream z, String name, String xml) throws IOException {
            z.putNextEntry(new ZipEntry(name));
            z.write(xml.getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
    }

    private static final String W = RiskSheet.WEIGHTS;

    @Test
    void theWorkbookSaysWhatTheDefaultsSay() throws IOException {
        RiskSheet s = RiskSheet.read(new Book().bytes());
        assertThat(RiskSheetService.differences(FlowRisk.Policy.defaults(), s)).isEmpty();
        assertThat(s.items()).isEqualTo(FlowRisk.Policy.defaults().items());
        assertThat(s.ratings()).extracting(r -> r.no() + r.level() + r.reason()).containsExactly("1H금액이 틀림", "3L"); // the example and what nobody rated are left out
        assertThat(s.warnings()).isEmpty();
    }

    @Test
    void editsAreFollowedWhereverTheRowsAre() throws IOException {
        Book b = new Book().set(W, 4, 8, 30).set(W, 9, 8, 5).set(W, 5, 4, 12).set(W, 13, 8, 55).set("비교", 5, 3, "높음");
        b.sheets.values().forEach(rows -> rows.add(0, new ArrayList<>(List.of("새 행")))); // everything one row further down
        assertThat(RiskSheetService.differences(FlowRisk.Policy.defaults(), RiskSheet.read(b.bytes()))).containsExactly("분기 가중치 25 → 30", "메서드 기준 [10, 16, 25] → [12, 16, 25]",
                "판단 불가 호출 가중치 10 → 5", "높음 점수 60 → 55", "영향도 L의 등급 MLL → HLL");
    }

    @Test
    void anItemTakenOutNoLongerCounts() throws IOException {
        Book b = new Book().set(W, 4, 8, 35);
        b.sheets.get(W).remove(8); // 판단 불가 호출 수, 10
        assertThat(RiskSheet.read(b.bytes()).items()).extracting(FlowRisk.Item::weight).containsExactly(35, 15, 15, 15, 20, 0);
    }

    @Test
    void aWrongWorkbookSaysWhatToCorrect() {
        invalid(new Book().set(W, 4, 8, 30), "합계가 105");
        invalid(new Book().set(W, 4, 8, "많이"), "H4");
        invalid(new Book().set(W, 4, 4, 20), "순서로 커져야");
        invalid(new Book().set(W, 4, 2, "소스 길이"), "소스 길이");
        invalid(new Book().set(W, 14, 8, 60), "적용 점수");
        invalid(new Book().set("비교", 3, 3, "X"), "매트릭스");
        invalid(new Book().set("평가표", 5, 5, "상"), "1번의 영향도");
        Book gone = new Book();
        gone.sheets.remove("비교");
        invalid(gone, "비교");
        assertThatThrownBy(() -> RiskSheet.read("not a workbook".getBytes(StandardCharsets.UTF_8))).isInstanceOf(IOException.class);
    }

    private static void invalid(Book b, String said) {
        assertThatThrownBy(() -> RiskSheet.read(b.bytes())).isInstanceOf(RiskSheet.Invalid.class).hasMessageContaining(said);
    }

    @Test
    void ratingsFindTheirFlowByTheAddress() throws IOException {
        RiskSheet s = RiskSheet.read(new Book().set("평가표", 6, 5, "보통").bytes());
        assertThat(RiskSheetService.address("post /a/{id}/save,/a/save")).isEqualTo(RiskSheetService.address("POST /a/save\n/a/{id}/save"));
        List<String> warnings = new ArrayList<>();
        Map<String, Decided> m = RiskSheetService.wanted(s.ratings(), Map.of(RiskSheetService.address("POST /a/save,/a/{id}/save"), List.of(new Flow("A#save", "M")),
                "GET /c", List.of(new Flow("C#one", "L"), new Flow("C#two", "L"))), warnings);
        assertThat(m).containsExactly(Map.entry("A#save", new Decided("H", "평가표 1번: 금액이 틀림")));
        assertThat(warnings).hasSize(2).anySatisfy(w -> assertThat(w).contains("2번", "최근 분석에 없어")).anySatisfy(w -> assertThat(w).contains("3번", "2개라"));
    }

    /** The workbook of this folder, when it is there: Excel writes shared strings and formulas, unlike the one above. */
    @Test
    void theRealWorkbookIsRead() throws IOException {
        Path file = Path.of("../docs/ontology/리스크기준표_검증거래목록.xlsx");
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isRegularFile(file));
        RiskSheet s = RiskSheet.read(Files.readAllBytes(file));
        assertThat(s.items()).hasSize(6);
        assertThat(s.ratings()).isNotEmpty().allSatisfy(r -> assertThat(r.call()).matches("(?s)[A-Z]+ /.*"));
    }
}
