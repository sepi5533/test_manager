package com.testmanager.analyzer.ontology;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Writes a risk table workbook people can fill in: what {@link RiskSheet} reads back, with formulas that show the score and the risk while
 * they edit. Every formula carries its value, so the workbook can be read before Excel saved it.
 */
final class RiskSheetWriter {

    /** A transaction to be rated. level and reason: given before, may be empty. */
    record Row(String menu, String name, String what, String level, String reason, String personal, String frequency, String opinion, String call, String proposed, String proposedReason, FlowRisk.Size size) {
    }

    // places in the cell formats of styles()
    private static final int TITLE = 1;
    private static final int HEAD = 2;
    private static final int TEXT = 3;
    private static final int CENTER = 4;
    private static final int INPUT = 5;
    private static final int PICK = 6;
    private static final int NOTE = 7;
    private static final int SCORE = 8;
    private static final int PERCENT = 9;
    private static final int SECTION = 10;
    private static final Map<String, String> NAMES = Map.of("H", "높음", "M", "보통", "L", "낮음");
    private static final List<String> LEVELS = List.of("H", "M", "L");
    private static final String PICKS = "높음,보통,낮음";
    /** Item, what it counts, why it weighs what it weighs; in the order of the policy. */
    private static final String[][] ITEMS = {{"분기 수", "조건문, 반복문, 예외 처리, 조건 연산자의 수", "조건이 많을수록 빠뜨리는 경우가 늘어남"}, {"메서드 수", "거래가 거치는 메서드 수", "처리 단계가 길수록 고칠 때 놓치는 곳이 늘어남"},
            {"SQL 복잡도", "가장 복잡한 SQL 하나에 들어 있는 조인, 서브쿼리, 함수, 조건(CASE) 수의 합", "쿼리 구성이 복잡할수록 처리 오류가 늘어남"}, {"SQL 수", "거래가 실행하는 SQL 문의 수", "조회와 저장이 많을수록 자료 처리 오류가 늘어남"},
            {"변경하는 테이블 수", "등록·수정·삭제하는 테이블의 수", "여러 테이블을 함께 바꾸면 일부만 저장되거나 서로 어긋날 수 있음"}, {"판단 불가 호출 수", "분석기가 대상을 찾지 못한 호출의 수", "간접 호출이 많다는 신호. 분석기의 한계도 섞여 있음"}};

    private RiskSheetWriter() {
    }

    private record Cell(Object value, String formula, int style) {
    }

    private static final class Sheet {
        final String name;
        final int[] widths;
        final TreeMap<Integer, TreeMap<Integer, Cell>> rows = new TreeMap<>();
        final List<String> picks = new ArrayList<>();
        int frozen;

        Sheet(String name, int... widths) {
            this.name = name;
            this.widths = widths;
        }

        /** Values side by side from the column on. */
        Sheet row(int row, int column, int style, Object... values) {
            for (int i = 0; i < values.length; i++) {
                set(row, column + i, style, values[i], null);
            }
            return this;
        }

        Sheet set(int row, int column, int style, Object value, String formula) {
            rows.computeIfAbsent(row, k -> new TreeMap<>()).put(column, new Cell(value, formula, style));
            return this;
        }

        void pick(String range, String values) {
            picks.add("<dataValidation type=\"list\" allowBlank=\"1\" showErrorMessage=\"1\" sqref=\"" + range + "\"><formula1>\"" + values + "\"</formula1></dataValidation>");
        }
    }

    /** leftOut: how many flows cannot be rated here when rows are all the others; null when rows are a choice. */
    static byte[] write(String system, long run, List<Row> rows, FlowRisk.Policy p, RiskSheet.Notes notes, Integer leftOut) {
        List<Sheet> sheets = List.of(guide(system, rows.size(), leftOut != null), ratings(rows, p, notes), weights(run, rows, p, notes), compared(rows, p), method(system, run, p, rows.size(), leftOut));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            StringBuilder types = new StringBuilder();
            StringBuilder book = new StringBuilder();
            StringBuilder rels = new StringBuilder();
            for (int i = 1; i <= sheets.size(); i++) {
                types.append("<Override PartName=\"/xl/worksheets/sheet" + i + ".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
                book.append("<sheet name=\"" + sheets.get(i - 1).name + "\" sheetId=\"" + i + "\" r:id=\"rId" + i + "\"/>");
                rels.append("<Relationship Id=\"rId" + i + "\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet" + i + ".xml\"/>");
                put(z, "xl/worksheets/sheet" + i + ".xml", xml(sheets.get(i - 1), i == 1));
            }
            put(z, "[Content_Types].xml", "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                    + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" + types + "</Types>");
            put(z, "_rels/.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\""
                    + " Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>");
            put(z, "xl/workbook.xml", "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\"><sheets>" + book
                    + "</sheets><calcPr calcId=\"191029\" fullCalcOnLoad=\"1\"/></workbook>");
            put(z, "xl/_rels/workbook.xml.rels", "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" + rels
                    + "<Relationship Id=\"rId99\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/></Relationships>");
            put(z, "xl/styles.xml", styles());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ the sheets

    private static Sheet guide(String system, int n, boolean all) {
        Sheet s = new Sheet("안내", 20, 110);
        s.row(1, 1, TITLE, "리스크 기준표 (" + system + ")");
        String[][] l = {{"목적", "거래마다 문제가 났을 때 업무 피해가 얼마나 큰지 업무 담당이 평가합니다. 이 문서의 내용이 테스트 매니저의 리스크 계산에 그대로 쓰입니다."},
                {"하실 일", "\"평가표\" 시트에서 노란 칸을 채워 주세요. " + (all ? "분석한 거래 " + n + "건이 모두 있습니다. 전부 채우지 않아도 되니 중요한 거래부터 평가해 주세요. 필수는" : n + "건이며, 필수는") + " 영향도와 판단 이유 두 칸입니다."},
                {"적용 방법", "저장한 뒤 테스트 매니저의 시스템 관리 > 리스크 기준표 탭에서 [엑셀 적용]으로 올립니다. 바뀔 내용을 먼저 확인한 뒤 적용합니다."},
                {"순서", "\"비교\" 시트에는 시스템이 매긴 등급이 있습니다. 먼저 보면 평가가 끌려갈 수 있으니 평가를 마친 뒤에 여세요."},
                {"모르는 거래", "영향도를 비워 두세요. 비워 둔 거래에는 시스템이 제안한 영향도를 씁니다."},
                {"거래 이름과 설명", "메뉴, 거래, 하는 일은 분석 결과로 만든 초안입니다. 실제와 다르면 고쳐 주세요."},
                {"거래 추가", "평가표 맨 아래에 번호, 영향도, 판단 이유, 호출 주소를 적으면 함께 적용됩니다. 호출 주소는 \"POST /경로\"처럼 적습니다."},
                {"가중치", "\"기능 복잡도 가중치\" 시트의 노란 칸에서 조정합니다. 적용 가중치의 합계는 100이어야 합니다. 바꾸면 변경 이력에 적어 주세요."}};
        int r = 3;
        for (String[] x : l) {
            s.set(r, 1, HEAD, x[0], null).set(r++, 2, TEXT, x[1], null);
        }
        s.set(++r, 1, SECTION, "영향도 고르는 법", null);
        for (String[] x : new String[][] {{"높음", "되돌리기 어렵거나 금전, 법규, 고객·임직원에게 직접 피해가 납니다. 예: 금액이 틀림, 필요한 자료가 사라짐"}, {"보통", "업무가 틀어지지만 담당자가 고칠 수 있습니다. 예: 상태나 기간이 잘못 저장됨"},
                {"낮음", "불편한 정도이고 자료는 그대로입니다. 예: 목록이 늦게 나오거나 안 나옴"}}) {
            s.set(++r, 1, HEAD, x[0], null).set(r, 2, TEXT, x[1], null);
        }
        return s;
    }

    private static Sheet ratings(List<Row> rows, FlowRisk.Policy p, RiskSheet.Notes notes) {
        Sheet s = new Sheet(RiskSheet.RATINGS, 7, 30, 30, 50, 11, 44, 11, 13, 11, 30, 55);
        s.set(1, 1, TITLE, "거래별 평가표", null).set(1, 5, HEAD, "평가자", null).set(1, 6, INPUT, notes.evaluator(), null);
        s.set(2, 1, NOTE, "노란 칸만 채워 주세요. *는 필수입니다.", null).set(2, 5, HEAD, "평가일", null).set(2, 6, INPUT, notes.evaluatedOn(), null);
        s.row(4, 1, HEAD, "번호", "메뉴", "거래", "하는 일", "영향도 *", "판단 이유 *", "개인정보", "기능 복잡도", "사용 빈도", "의견", "호출 주소");
        s.row(5, 1, NOTE, "예시", "공통업무 > 게시판 (가상 거래)", "부서 게시글 수정", "게시글의 제목과 내용을 바꿉니다.", "보통", "잘못 저장돼도 작성자가 다시 고칠 수 있음", "아니오", "(자동)", "높음", "적용되지 않는 예시입니다.", "");
        for (int i = 0; i < rows.size(); i++) {
            Row x = rows.get(i);
            int r = 6 + i;
            s.set(r, 1, CENTER, i + 1, null).row(r, 2, INPUT, x.menu(), x.name(), x.what()).set(r, 5, PICK, NAMES.getOrDefault(x.level(), ""), null).set(r, 6, INPUT, x.reason(), null).set(r, 7, PICK, x.personal(), null)
                    .set(r, 8, CENTER, NAMES.get(p.likelihood(0, p.score(x.size()))), "'" + RiskSheet.WEIGHTS + "'!K" + (22 + i)).set(r, 9, PICK, x.frequency(), null).set(r, 10, INPUT, x.opinion(), null).set(r, 11, TEXT, x.call(), null);
        }
        int last = 5 + rows.size() + 100;
        s.pick("E6:E" + last, PICKS);
        s.pick("G6:G" + last, "예,아니오");
        s.pick("I6:I" + last, PICKS);
        s.frozen = 4;
        return s;
    }

    private static Sheet weights(long run, List<Row> rows, FlowRisk.Policy p, RiskSheet.Notes notes) {
        Sheet s = new Sheet(RiskSheet.WEIGHTS, 7, 30, 48, 11, 11, 11, 11, 11, 44, 34, 14);
        s.set(1, 1, TITLE, "기능 복잡도 가중치", null).set(2, 1, NOTE, "결함 발생 가능성을 기능 복잡도로 봅니다. 노란 칸을 바꾸면 점수, 등급, \"비교\" 시트의 최종 리스크가 함께 바뀝니다.", null);
        s.set(4, 1, SECTION, "1. 항목과 가중치", null).row(5, 1, HEAD, "번호", "항목", "재는 것", "1점 (이상)", "2점 (이상)", "3점 (이상)", "제안 가중치", "적용 가중치", "제안 이유", "결정 근거 (선택)");
        List<FlowRisk.Item> usual = FlowRisk.Policy.defaults().items();
        for (int i = 0; i < 6; i++) {
            FlowRisk.Item it = p.items().get(i);
            Map<String, String> old = notes.items().getOrDefault(ITEMS[i][0], Map.of());
            s.row(6 + i, 1, CENTER, i + 1).row(6 + i, 2, TEXT, ITEMS[i][0], ITEMS[i][1]).row(6 + i, 4, PICK, it.from().get(0), it.from().get(1), it.from().get(2)).set(6 + i, 7, CENTER, usual.get(i).weight(), null)
                    .set(6 + i, 8, PICK, it.weight(), null).set(6 + i, 9, TEXT, or(old.get("제안 이유"), ITEMS[i][2]), null).set(6 + i, 10, INPUT, or(old.get("결정 근거"), ""), null);
        }
        s.set(12, 2, HEAD, "합계", null).set(12, 7, CENTER, 100, "SUM(G6:G11)").set(12, 8, CENTER, 100, "SUM(H6:H11)").set(12, 9, TEXT, "합계 100, 정상", "IF(H12=100,\"합계 100, 정상\",\"적용 가중치의 합계를 100으로 맞춰 주세요\")");
        s.set(14, 1, SECTION, "2. 등급 기준 (점수는 0~100점)", null).row(15, 1, HEAD, "번호", "등급", "뜻", "", "", "", "제안 점수", "적용 점수", "제안 이유", "결정 근거 (선택)");
        FlowRisk.Policy d = FlowRisk.Policy.defaults();
        Object[][] grades = {{"높음", "이 점수 이상", d.high(), p.high()}, {"보통", "이 점수 이상, 높음 미만", d.medium(), p.medium()}};
        for (int i = 0; i < 2; i++) {
            Map<String, String> old = notes.items().getOrDefault((String) grades[i][0], Map.of());
            s.row(16 + i, 1, CENTER, i + 1).row(16 + i, 2, TEXT, grades[i][0], grades[i][1]).set(16 + i, 7, CENTER, grades[i][2], null).set(16 + i, 8, PICK, grades[i][3], null).set(16 + i, 9, TEXT, "공통 기준", null)
                    .set(16 + i, 10, INPUT, or(old.get("결정 근거"), ""), null);
        }
        s.row(18, 1, CENTER, 3).row(18, 2, TEXT, "낮음", "보통 미만");
        s.set(20, 1, SECTION, "3. 거래별 산정 (측정값은 분석 RUN " + run + ")", null).row(21, 1, HEAD, "번호", "거래", "호출 주소", "분기 수", "메서드 수", "SQL 복잡도", "SQL 수", "변경하는 테이블 수", "판단 불가 호출 수", "점수", "기능 복잡도");
        for (int i = 0; i < rows.size(); i++) {
            int r = 22 + i;
            Row x = rows.get(i);
            s.set(r, 1, CENTER, i + 1, RiskSheet.RATINGS + "!A" + (6 + i)).set(r, 2, TEXT, x.name(), RiskSheet.RATINGS + "!C" + (6 + i)).set(r, 3, TEXT, x.call(), RiskSheet.RATINGS + "!K" + (6 + i));
            StringBuilder sum = new StringBuilder();
            for (int k = 0; k < 6; k++) {
                String c = (char) ('D' + k) + String.valueOf(r);
                s.set(r, 4 + k, CENTER, x.size().values().get(k), null);
                sum.append(k == 0 ? "" : "+").append("((" + c + ">=$D$" + (6 + k) + ")+(" + c + ">=$E$" + (6 + k) + ")+(" + c + ">=$F$" + (6 + k) + "))*$H$" + (6 + k));
            }
            double score = p.score(x.size());
            s.set(r, 10, SCORE, score, "IF($H$12=0,0,ROUND((" + sum + ")/3/$H$12*100,1))");
            s.set(r, 11, CENTER, NAMES.get(p.likelihood(0, score)), "IF(J" + r + ">=$H$16,\"높음\",IF(J" + r + ">=$H$17,\"보통\",\"낮음\"))");
        }
        int h = 24 + rows.size();
        s.set(h, 1, SECTION, "4. 변경 이력", null).row(h + 1, 1, HEAD, "번호", "결정일", "바꾼 항목", "이전 값", "새 값", "결정자", "결정 근거 (선택)");
        for (int i = 0; i < Math.max(10, notes.history().size() + 5); i++) {
            List<String> old = i < notes.history().size() ? notes.history().get(i) : List.of();
            s.set(h + 2 + i, 1, CENTER, i + 1, null);
            for (int c = 0; c < 6; c++) {
                s.set(h + 2 + i, 2 + c, INPUT, c < old.size() ? old.get(c) : "", null);
            }
        }
        return s;
    }

    private static Sheet compared(List<Row> rows, FlowRisk.Policy p) {
        Sheet s = new Sheet(RiskSheet.COMPARED, 7, 34, 16, 16, 18, 14, 44, 55);
        int last = 12 + rows.size();
        s.set(1, 1, TITLE, "업무 평가와 시스템 등급 비교", null).set(2, 1, NOTE, "평가를 마친 뒤에 보세요. 노란 칸(리스크 매트릭스) 말고는 입력할 칸이 없습니다.", null);
        s.set(4, 3, SECTION, "리스크 매트릭스: 영향도(세로) × 기능 복잡도(가로)", null).set(5, 3, HEAD, "", null).row(5, 4, HEAD, "높음", "보통", "낮음");
        for (int i = 0; i < 3; i++) {
            String l = LEVELS.get(i);
            s.set(6 + i, 3, HEAD, NAMES.get(l), null);
            for (int k = 0; k < 3; k++) {
                s.set(6 + i, 4 + k, PICK, p.risk(l, LEVELS.get(k)), null);
            }
        }
        s.pick("D6:F8", "H,M,L");
        long rated = rows.stream().filter(x -> !x.level().isEmpty()).count();
        long same = rows.stream().filter(x -> x.level().equals(x.proposed())).count();
        s.set(4, 1, HEAD, rated, "COUNTIF($C$13:$C$" + last + ",\"?*\")").set(4, 2, TEXT, "평가한 거래 수", null).set(5, 1, HEAD, same, "COUNTIF($E$13:$E$" + last + ",\"일치\")").set(5, 2, TEXT, "시스템 등급과 일치한 수", null);
        s.set(6, 1, PERCENT, rated == 0 ? 0d : (double) same / rated, "IF(A4=0,0,A5/A4)").set(6, 2, TEXT, "일치율", null);
        s.row(12, 1, HEAD, "번호", "거래", "업무 평가", "시스템 등급", "비교", "최종 리스크", "시스템 판정 사유", "호출 주소");
        for (int i = 0; i < rows.size(); i++) {
            Row x = rows.get(i);
            int r = 13 + i;
            String e = RiskSheet.RATINGS + "!E" + (6 + i);
            String k = RiskSheet.RATINGS + "!H" + (6 + i);
            boolean given = !x.level().isEmpty();
            String said = !given ? "미평가" : x.level().equals(x.proposed()) ? "일치" : LEVELS.indexOf(x.level()) < LEVELS.indexOf(x.proposed()) ? "업무가 더 높음" : "업무가 더 낮음";
            s.set(r, 1, CENTER, i + 1, RiskSheet.RATINGS + "!A" + (6 + i)).set(r, 2, TEXT, x.name(), RiskSheet.RATINGS + "!C" + (6 + i));
            s.set(r, 3, CENTER, NAMES.getOrDefault(x.level(), ""), "IF(" + e + "=\"\",\"\"," + e + ")").set(r, 4, CENTER, NAMES.get(x.proposed()), null);
            s.set(r, 5, CENTER, said, "IF(C" + r + "=\"\",\"미평가\",IF(C" + r + "=D" + r + ",\"일치\",IF(MATCH(C" + r + ",$C$6:$C$8,0)<MATCH(D" + r + ",$C$6:$C$8,0),\"업무가 더 높음\",\"업무가 더 낮음\")))");
            s.set(r, 6, CENTER, given ? p.risk(x.level(), p.likelihood(0, p.score(x.size()))) : "", "IF(C" + r + "=\"\",\"\",INDEX($D$6:$F$8,MATCH(C" + r + ",$C$6:$C$8,0),MATCH(" + k + ",$D$5:$F$5,0)))");
            s.set(r, 7, TEXT, x.proposedReason(), null).set(r, 8, TEXT, x.call(), RiskSheet.RATINGS + "!K" + (6 + i));
        }
        return s;
    }

    private static Sheet method(String system, long run, FlowRisk.Policy p, int n, Integer leftOut) {
        Sheet s = new Sheet("산정 방법", 22, 110);
        s.set(1, 1, TITLE, "산정 방법과 한계", null);
        String[][] l = {{"대상", system + " 백엔드 분석 RUN " + run + "의 거래 흐름. 테스트 매니저가 " + java.time.LocalDate.now() + "에 만들었습니다."},
                {"최종 리스크", "영향도와 발생 가능성을 \"비교\" 시트의 리스크 매트릭스로 합칩니다. 종료되지 않은 결함이나 최근 공식 결과 FAIL이 있는 거래는 복잡도와 관계없이 발생 가능성을 높음으로 봅니다. 그런 거래는 이 문서의 값보다 높게 나올 수 있습니다."},
                {"시스템 등급", "높음: 핵심 테이블 삭제, 금액 컬럼 변경, 대외 연계 중 하나. 보통: 핵심 테이블 등록·수정. 낮음: 나머지."},
                leftOut != null ? new String[] {"담은 거래", "분석한 거래 " + (n + leftOut) + "건 중 " + n + "건을 메뉴 순서로 담았습니다." + (leftOut == 0 ? "" : " 나머지 " + leftOut + "건은 호출 주소로 구분할 수 없어 뺐습니다(화면이 부르지 않는 배치 등이거나, 여러 거래의 주소가 같음).")}
                        : new String[] {"표본 선정", "시스템 등급별로 고르게, 화면에서 부르는 거래를 먼저, 메뉴가 섞이도록 뽑습니다. 무작위 표본이 아니므로 일치율을 전체 정확도로 해석하면 안 됩니다."},
                {"기능 복잡도 점수", "항목마다 0~3점을 주고 가중치를 곱해 100점으로 환산합니다. " + p.sharedFlows() + "개가 넘는 거래가 함께 쓰는 공통 메서드와 공통 SQL은 세지 않습니다."},
                {"한계", "소스의 양과 구조만 봅니다. 거래 이름과 하는 일은 메뉴, 화면, SQL로 만든 초안이며 화면을 실행해 확인한 것이 아닙니다."}};
        for (int i = 0; i < l.length; i++) {
            s.set(3 + i, 1, HEAD, l[i][0], null).set(3 + i, 2, TEXT, l[i][1], null);
        }
        return s;
    }

    private static String or(String a, String b) {
        return a == null || a.isEmpty() ? b : a;
    }

    // ------------------------------------------------------------------ XML

    private static String xml(Sheet s, boolean first) {
        StringBuilder x = new StringBuilder("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetPr><pageSetUpPr fitToPage=\"1\"/></sheetPr><sheetViews><sheetView showGridLines=\"0\"" + (first ? " tabSelected=\"1\"" : "") + " workbookViewId=\"0\">");
        if (s.frozen > 0) {
            x.append("<pane ySplit=\"" + s.frozen + "\" topLeftCell=\"A" + (s.frozen + 1) + "\" activePane=\"bottomLeft\" state=\"frozen\"/>");
        }
        x.append("</sheetView></sheetViews><cols>");
        for (int i = 0; i < s.widths.length; i++) {
            x.append("<col min=\"" + (i + 1) + "\" max=\"" + (i + 1) + "\" width=\"" + s.widths[i] + "\" customWidth=\"1\"/>");
        }
        x.append("</cols><sheetData>");
        s.rows.forEach((r, cells) -> {
            x.append("<row r=\"" + r + "\">");
            cells.forEach((c, v) -> {
                String at = "<c r=\"" + (char) ('A' + c - 1) + r + "\" s=\"" + v.style() + "\"";
                String f = v.formula() == null ? "" : "<f>" + esc(v.formula()) + "</f>";
                if (v.value() instanceof Number) {
                    x.append(at + ">" + f + "<v>" + v.value() + "</v></c>");
                } else if (!f.isEmpty()) {
                    x.append(at + " t=\"str\">" + f + "<v>" + esc(v.value()) + "</v></c>");
                } else if ("".equals(v.value()) || v.value() == null) {
                    x.append(at + "/>");
                } else {
                    x.append(at + " t=\"inlineStr\"><is><t xml:space=\"preserve\">" + esc(v.value()) + "</t></is></c>");
                }
            });
            x.append("</row>");
        });
        x.append("</sheetData>");
        if (!s.picks.isEmpty()) {
            x.append("<dataValidations count=\"" + s.picks.size() + "\">" + String.join("", s.picks) + "</dataValidations>");
        }
        return x.append("<pageMargins left=\"0.4\" right=\"0.4\" top=\"0.5\" bottom=\"0.5\" header=\"0.3\" footer=\"0.3\"/><pageSetup paperSize=\"9\" orientation=\"landscape\" fitToWidth=\"1\" fitToHeight=\"0\"/></worksheet>").toString();
    }

    private static String styles() {
        String font = "<name val=\"맑은 고딕\"/>";
        String center = "<alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/>";
        String text = "<alignment vertical=\"center\" wrapText=\"1\"/>";
        String side = " style=\"thin\"><color rgb=\"FFBFC7D1\"/></";
        StringBuilder x = new StringBuilder("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"0.0\"/></numFmts><fonts count=\"5\"><font><sz val=\"10\"/>" + font
                + "</font><font><b/><sz val=\"14\"/>" + font + "</font><font><b/><sz val=\"10\"/>" + font + "</font><font><sz val=\"10\"/><color rgb=\"FF6B7280\"/>" + font + "</font><font><b/><sz val=\"11\"/>" + font + "</font></fonts>"
                + "<fills count=\"4\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill><fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFE2E8F0\"/></patternFill></fill>"
                + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFFF9DB\"/></patternFill></fill></fills><borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border><border><left" + side + "left><right" + side
                + "right><top" + side + "top><bottom" + side + "bottom><diagonal/></border></borders><cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"11\">");
        // font, fill, border, number format, alignment: in the order of the constants
        Object[][] l = {{0, 0, 0, 0, ""}, {1, 0, 0, 0, ""}, {2, 2, 1, 0, center}, {0, 0, 1, 0, text}, {0, 0, 1, 0, center}, {0, 3, 1, 0, text}, {0, 3, 1, 0, center}, {3, 0, 0, 0, ""}, {0, 0, 1, 164, center}, {2, 2, 1, 9, center}, {4, 0, 0, 0, ""}};
        for (Object[] f : l) {
            x.append("<xf numFmtId=\"" + f[3] + "\" fontId=\"" + f[0] + "\" fillId=\"" + f[1] + "\" borderId=\"" + f[2] + "\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\">" + f[4] + "</xf>");
        }
        return x + "</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>";
    }

    private static String esc(Object o) {
        return String.valueOf(o).replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\uFFFE\\uFFFF]", "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static void put(ZipOutputStream z, String name, String xml) throws IOException {
        z.putNextEntry(new ZipEntry(name));
        z.write(("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" + xml).getBytes(StandardCharsets.UTF_8));
        z.closeEntry();
    }
}
