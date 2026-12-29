package com.testmanager.analyzer.ontology;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/**
 * What the risk table workbook (docs/ontology 리스크기준표_검증거래목록.xlsx) says: weights and cutoffs of the complexity, the scores that are high
 * and medium, the risk table, and how bad people rated a failure of a transaction. Cells are found by the texts of their headings, so rows
 * and columns may be moved or added. Formulas count with the value Excel saved.
 */
record RiskSheet(List<FlowRisk.Item> items, int high, int medium, Map<String, String> table, List<Rating> ratings, List<String> warnings) {

    /** level: H, M, L. call: "POST /a", further addresses of the same transaction on their own lines. */
    record Rating(int no, String level, String reason, String call) {
    }

    /** The workbook cannot be used as it is; the message says what to correct. */
    static class Invalid extends RuntimeException {
        Invalid(String message) {
            super(message);
        }
    }

    static final String WEIGHTS = "기능 복잡도 가중치";
    static final String RATINGS = "평가표";
    static final String COMPARED = "비교";
    static final Map<String, String> LEVELS = Map.of("높음", "H", "보통", "M", "낮음", "L", "H", "H", "M", "M", "L", "L");
    /** Heading of an item in the workbook → what the analyzer counts. */
    private static final Map<String, String> KEYS = Map.of("분기 수", "branches", "메서드 수", "methods", "SQL 복잡도", "sqlComplexity", "SQL 수", "sqls", "변경하는 테이블 수", "writeTables", "판단 불가 호출 수", "gaps");
    private static final long MAX_BYTES = 50_000_000;

    static RiskSheet read(byte[] xlsx) throws IOException {
        Map<String, Sheet> sheets = sheets(xlsx);
        Sheet w = sheet(sheets, WEIGHTS);
        List<FlowRisk.Item> items = items(w);
        int[] scores = scores(w);
        List<String> warnings = new ArrayList<>();
        return new RiskSheet(items, scores[0], scores[1], table(sheet(sheets, COMPARED)), ratings(sheet(sheets, RATINGS), sheet(sheets, COMPARED), warnings), warnings);
    }

    // ------------------------------------------------------------------ what the sheets mean

    private static List<FlowRisk.Item> items(Sheet s) {
        int[] name = s.find("항목", "적용 가중치");
        int[] from = {s.column(name[0], "1점"), s.column(name[0], "2점"), s.column(name[0], "3점")};
        int weight = s.column(name[0], "적용 가중치");
        Map<String, FlowRisk.Item> found = new HashMap<>();
        int sum = 0;
        List<FlowRisk.Item> known = FlowRisk.Policy.defaults().items();
        for (int r = name[0] + 1; r <= s.last() && !s.text(r, name[1]).startsWith("합계"); r++) {
            String title = s.text(r, name[1]);
            if (title.isEmpty()) {
                continue;
            }
            String key = KEYS.get(title);
            if (key == null) {
                throw new Invalid(s.name() + " 시트의 항목 \"" + title + "\"은(는) 프로그램이 측정하지 못합니다. 측정하는 항목: " + String.join(", ", new TreeMap<>(KEYS).keySet()));
            }
            List<Integer> f = List.of(s.number(r, from[0]), s.number(r, from[1]), s.number(r, from[2]));
            if (f.get(0) >= f.get(1) || f.get(1) >= f.get(2)) {
                throw new Invalid(s.name() + " 시트의 \"" + title + "\" 기준은 1점, 2점, 3점 순서로 커져야 합니다: " + f);
            }
            int n = s.number(r, weight);
            sum += n;
            String label = known.stream().filter(i -> i.key().equals(key)).findFirst().orElseThrow().label();
            if (found.put(key, new FlowRisk.Item(key, label, f, n)) != null) {
                throw new Invalid(s.name() + " 시트에 항목 \"" + title + "\"이(가) 두 번 있습니다");
            }
        }
        if (sum != 100) {
            throw new Invalid(s.name() + " 시트의 적용 가중치 합계가 " + sum + "입니다. 100으로 맞춰야 합니다");
        }
        // an item taken out of the sheet no longer counts
        return known.stream().map(i -> found.getOrDefault(i.key(), new FlowRisk.Item(i.key(), i.label(), i.from(), 0))).toList();
    }

    private static int[] scores(Sheet s) {
        int[] name = s.find("등급", "적용 점수");
        int value = s.column(name[0], "적용 점수");
        Map<String, Integer> m = new HashMap<>();
        for (int r = name[0] + 1; r <= name[0] + 3; r++) {
            String level = LEVELS.get(s.text(r, name[1]));
            if ("H".equals(level) || "M".equals(level)) {
                m.put(level, s.number(r, value));
            }
        }
        if (m.size() < 2 || m.get("M") >= m.get("H") || m.get("H") > 100) {
            throw new Invalid(s.name() + " 시트의 적용 점수는 높음과 보통이 모두 있고, 높음이 보통보다 크고 100 이하여야 합니다");
        }
        return new int[] {m.get("H"), m.get("M")};
    }

    private static Map<String, String> table(Sheet s) {
        int[] title = s.find("리스크 매트릭스", null);
        Map<String, Integer> columns = new HashMap<>();
        for (int c = title[1] + 1; c <= title[1] + 3; c++) {
            columns.put(LEVELS.getOrDefault(s.text(title[0] + 1, c), "?"), c);
        }
        Map<String, String> out = new TreeMap<>();
        for (int r = title[0] + 2; r <= title[0] + 4; r++) {
            String impact = LEVELS.get(s.text(r, title[1]));
            StringBuilder row = new StringBuilder();
            for (String l : List.of("H", "M", "L")) {
                row.append(columns.containsKey(l) ? LEVELS.getOrDefault(s.text(r, columns.get(l)), "?") : "?");
            }
            if (impact == null || row.indexOf("?") >= 0) {
                throw new Invalid(s.name() + " 시트의 리스크 매트릭스는 영향도와 기능 복잡도의 높음, 보통, 낮음마다 H, M, L 중 하나가 있어야 합니다");
            }
            out.put(impact, row.toString());
        }
        if (out.size() != 3) {
            throw new Invalid(s.name() + " 시트의 리스크 매트릭스에 같은 영향도가 두 번 있습니다");
        }
        return out;
    }

    private static List<Rating> ratings(Sheet s, Sheet compared, List<String> warnings) {
        int[] no = s.find("번호", "영향도");
        // beside the rating when the sheet has the column, else in the sheet of comparison
        Sheet from = s.rows().get(no[0]).containsValue("호출 주소") ? s : compared;
        int[] at = from == s ? no : compared.find("번호", "호출 주소");
        int address = from.column(at[0], "호출 주소");
        Map<String, String> calls = new HashMap<>();
        for (int r = at[0] + 1; r <= from.last(); r++) {
            if (!from.text(r, address).isEmpty()) {
                calls.put(from.text(r, at[1]), from.text(r, address));
            }
        }
        if (calls.isEmpty() || calls.containsKey("")) {
            throw new Invalid(from.name() + " 시트의 번호나 호출 주소를 읽지 못했습니다. Excel에서 열어 저장하면 수식의 값이 채워집니다");
        }
        int level = s.column(no[0], "영향도");
        int why = s.column(no[0], "판단 이유");
        Map<String, Rating> out = new LinkedHashMap<>();
        for (int r = no[0] + 1; r <= s.last(); r++) {
            String n = s.text(r, no[1]);
            String given = s.text(r, level);
            if (!n.matches("\\d{1,6}") || given.isEmpty()) {
                continue; // the example, and what nobody rated
            }
            if (!LEVELS.containsKey(given)) {
                throw new Invalid(s.name() + " " + n + "번의 영향도는 높음, 보통, 낮음 중 하나여야 합니다: " + given);
            }
            if (!calls.containsKey(n)) {
                warnings.add(s.name() + " " + n + "번: 호출 주소가 없어 적용하지 못함");
                continue;
            }
            if (out.put(n, new Rating(Integer.parseInt(n), LEVELS.get(given), s.text(r, why), calls.get(n))) != null) {
                throw new Invalid(s.name() + "에 " + n + "번이 두 번 있습니다");
            }
        }
        return List.copyOf(out.values());
    }

    // ------------------------------------------------------------------ what people wrote beside the values, kept in a new workbook

    /**
     * transactions: one for each numbered row of the ratings, heading (without what follows a space and *) → text, with "호출 주소".
     * items and scores: name in the sheet of weights → heading → text. history: rows of the change history, without the number.
     */
    record Notes(List<Map<String, String>> transactions, Map<String, Map<String, String>> items, List<List<String>> history, String evaluator, String evaluatedOn) {
        static final Notes NONE = new Notes(List.of(), Map.of(), List.of(), "", "");
    }

    static Notes notes(byte[] xlsx) throws IOException {
        Map<String, Sheet> sheets = sheets(xlsx);
        Sheet s = sheet(sheets, RATINGS);
        Sheet w = sheet(sheets, WEIGHTS);
        int[] no = s.find("번호", "영향도");
        Map<String, String> calls = new HashMap<>();
        if (!s.rows().get(no[0]).containsValue("호출 주소")) {
            Sheet c = sheet(sheets, COMPARED);
            int[] at = c.find("번호", "호출 주소");
            int address = c.column(at[0], "호출 주소");
            c.rows().tailMap(at[0], false).forEach((r, cells) -> calls.put(c.text(r, at[1]), c.text(r, address)));
        }
        List<Map<String, String>> transactions = new ArrayList<>();
        s.rows().tailMap(no[0], false).forEach((r, cells) -> {
            if (s.text(r, no[1]).matches("\\d{1,6}")) {
                Map<String, String> m = headed(s, no[0], r);
                m.putIfAbsent("호출 주소", calls.getOrDefault(s.text(r, no[1]), ""));
                transactions.add(m);
            }
        });
        Map<String, Map<String, String>> items = new HashMap<>();
        for (int[] at : List.of(w.find("항목", "적용 가중치"), w.find("등급", "적용 점수"))) {
            for (int r = at[0] + 1; r <= w.last() && !w.text(r, at[1]).isEmpty() && !w.text(r, at[1]).startsWith("합계"); r++) {
                items.put(w.text(r, at[1]), headed(w, at[0], r));
            }
        }
        List<List<String>> history = new ArrayList<>();
        w.rows().entrySet().stream().filter(e -> e.getValue().containsValue("결정일")).findFirst().ifPresent(h -> w.rows().tailMap(h.getKey(), false).forEach((r, cells) -> {
            List<String> l = new ArrayList<>();
            h.getValue().keySet().forEach(c -> l.add(w.text(r, c)));
            l.remove(0);
            if (l.stream().anyMatch(v -> !v.isEmpty())) {
                l.set(0, date(l.get(0)));
                history.add(l);
            }
        }));
        return new Notes(transactions, items, history, beside(s, "평가자"), date(beside(s, "평가일")));
    }

    private static Map<String, String> headed(Sheet s, int header, int row) {
        Map<String, String> m = new LinkedHashMap<>();
        s.rows().get(header).forEach((c, h) -> m.putIfAbsent(h.replaceAll("\\s*(\\*|\\(.*)$", ""), s.text(row, c)));
        return m;
    }

    private static String beside(Sheet s, String heading) {
        return s.rows().entrySet().stream().flatMap(r -> r.getValue().entrySet().stream().filter(c -> c.getValue().equals(heading)).map(c -> s.text(r.getKey(), c.getKey() + 1))).findFirst().orElse("");
    }

    /** Excel stores a day as the number of days since 1899-12-30. */
    private static String date(String v) {
        return v.matches("[3-6]\\d{4}") ? java.time.LocalDate.of(1899, 12, 30).plusDays(Long.parseLong(v)).toString() : v;
    }

    // ------------------------------------------------------------------ the file: a zip with one XML for each sheet

    /** Cells by row and column, both from 1. */
    private record Sheet(String name, TreeMap<Integer, TreeMap<Integer, String>> rows) {
        String text(int row, int column) {
            return rows.getOrDefault(row, new TreeMap<>()).getOrDefault(column, "");
        }

        int last() {
            return rows.isEmpty() ? 0 : rows.lastKey();
        }

        /** Place of the first cell that starts with the text, in a row that also has the other heading. */
        int[] find(String text, String other) {
            for (Map.Entry<Integer, TreeMap<Integer, String>> r : rows.entrySet()) {
                for (Map.Entry<Integer, String> c : r.getValue().entrySet()) {
                    if (c.getValue().startsWith(text) && (other == null || r.getValue().values().stream().anyMatch(v -> v.startsWith(other)))) {
                        return new int[] {r.getKey(), c.getKey()};
                    }
                }
            }
            throw new Invalid(name + " 시트에서 \"" + text + (other == null ? "" : "\", \"" + other) + "\" 제목을 찾지 못했습니다");
        }

        int column(int row, String heading) {
            return rows.get(row).entrySet().stream().filter(c -> c.getValue().startsWith(heading)).map(Map.Entry::getKey).findFirst()
                    .orElseThrow(() -> new Invalid(name + " 시트에서 \"" + heading + "\" 제목을 찾지 못했습니다"));
        }

        int number(int row, int column) {
            try {
                int n = new BigDecimal(text(row, column)).intValueExact();
                if (n >= 0) {
                    return n;
                }
            } catch (NumberFormatException | ArithmeticException e) {
                // said below
            }
            throw new Invalid(name + " 시트 " + (char) ('A' + column - 1) + row + " 칸에는 0 이상의 정수가 있어야 합니다: \"" + text(row, column) + "\"");
        }
    }

    private static Sheet sheet(Map<String, Sheet> sheets, String name) {
        Sheet s = sheets.get(name);
        if (s == null) {
            throw new Invalid("\"" + name + "\" 시트가 없습니다");
        }
        return s;
    }

    private static Map<String, Sheet> sheets(byte[] xlsx) throws IOException {
        Map<String, byte[]> parts = new HashMap<>();
        long size = 0;
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(xlsx), StandardCharsets.UTF_8)) {
            for (ZipEntry e = z.getNextEntry(); e != null; e = z.getNextEntry()) {
                if (e.getName().startsWith("xl/") && (e.getName().endsWith(".xml") || e.getName().endsWith(".rels"))) {
                    byte[] b = z.readNBytes((int) (MAX_BYTES - size) + 1);
                    size += b.length;
                    if (size > MAX_BYTES) {
                        throw new Invalid("문서가 너무 큽니다");
                    }
                    parts.put(e.getName(), b);
                }
            }
        }
        if (!parts.containsKey("xl/workbook.xml") || !parts.containsKey("xl/_rels/workbook.xml.rels")) {
            throw new IOException("Excel 문서(.xlsx)가 아니거나 저장이 끝나지 않았습니다");
        }
        try {
            Map<String, String> files = new HashMap<>(); // relation → part
            each(parts.get("xl/_rels/workbook.xml.rels"), "Relationship", x -> {
                String t = x.getAttributeValue(null, "Target");
                files.put(x.getAttributeValue(null, "Id"), t.startsWith("/") ? t.substring(1) : "xl/" + t);
            });
            List<String> shared = parts.containsKey("xl/sharedStrings.xml") ? strings(parts.get("xl/sharedStrings.xml")) : List.of();
            Map<String, String> names = new LinkedHashMap<>();
            each(parts.get("xl/workbook.xml"), "sheet", x -> {
                for (int i = 0; i < x.getAttributeCount(); i++) {
                    if ("id".equals(x.getAttributeLocalName(i))) {
                        names.put(x.getAttributeValue(null, "name").strip(), files.get(x.getAttributeValue(i)));
                    }
                }
            });
            Map<String, Sheet> out = new HashMap<>();
            for (Map.Entry<String, String> n : names.entrySet()) {
                if (parts.containsKey(n.getValue())) {
                    out.put(n.getKey(), new Sheet(n.getKey(), cells(parts.get(n.getValue()), shared)));
                }
            }
            return out;
        } catch (XMLStreamException e) {
            throw new IOException("문서의 내용을 읽지 못했습니다: " + e.getMessage(), e);
        }
    }

    private interface Element {
        void at(XMLStreamReader x) throws XMLStreamException;
    }

    private static XMLStreamReader open(byte[] xml) throws XMLStreamException {
        XMLInputFactory f = XMLInputFactory.newFactory();
        f.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        f.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        return f.createXMLStreamReader(new ByteArrayInputStream(xml));
    }

    private static void each(byte[] xml, String name, Element e) throws XMLStreamException {
        XMLStreamReader x = open(xml);
        while (x.hasNext()) {
            if (x.next() == XMLStreamConstants.START_ELEMENT && name.equals(x.getLocalName())) {
                e.at(x);
            }
        }
    }

    private static List<String> strings(byte[] xml) throws XMLStreamException {
        List<String> out = new ArrayList<>();
        each(xml, "si", x -> out.add(text(x, "si")));
        return out;
    }

    /** The text inside the element, its parts put together; how it is read aloud (rPh) is no part of it. */
    private static String text(XMLStreamReader x, String end) throws XMLStreamException {
        StringBuilder b = new StringBuilder();
        int aloud = 0;
        while (x.hasNext()) {
            int e = x.next();
            if (e == XMLStreamConstants.START_ELEMENT) {
                if ("rPh".equals(x.getLocalName())) {
                    aloud++;
                } else if ("t".equals(x.getLocalName()) && aloud == 0) {
                    b.append(x.getElementText());
                }
            } else if (e == XMLStreamConstants.END_ELEMENT) {
                if ("rPh".equals(x.getLocalName())) {
                    aloud--;
                } else if (end.equals(x.getLocalName())) {
                    break;
                }
            }
        }
        return b.toString();
    }

    private static TreeMap<Integer, TreeMap<Integer, String>> cells(byte[] xml, List<String> shared) throws XMLStreamException {
        TreeMap<Integer, TreeMap<Integer, String>> rows = new TreeMap<>();
        each(xml, "c", x -> {
            String place = x.getAttributeValue(null, "r");
            String type = x.getAttributeValue(null, "t");
            String v = "";
            while (x.hasNext()) {
                int e = x.next();
                if (e == XMLStreamConstants.START_ELEMENT && "v".equals(x.getLocalName())) {
                    v = x.getElementText();
                } else if (e == XMLStreamConstants.START_ELEMENT && "is".equals(x.getLocalName())) {
                    v = text(x, "is");
                } else if (e == XMLStreamConstants.END_ELEMENT && "c".equals(x.getLocalName())) {
                    break;
                }
            }
            if ("s".equals(type) && !v.isEmpty()) {
                v = shared.get(Integer.parseInt(v));
            } else if (type == null && v.endsWith(".0")) {
                v = v.substring(0, v.length() - 2);
            }
            if (place == null || v.isBlank()) {
                return;
            }
            int column = 0;
            int i = 0;
            for (; Character.isLetter(place.charAt(i)); i++) {
                column = column * 26 + place.charAt(i) - 'A' + 1;
            }
            rows.computeIfAbsent(Integer.valueOf(place.substring(i)), k -> new TreeMap<>()).put(column, v.strip());
        });
        return rows;
    }
}
