package com.testmanager.analyzer.ontology;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.ontology.RiskSheetDraft.Candidate;
import com.testmanager.analyzer.ontology.RiskSheetWriter.Row;

class RiskSheetWriterTest {

    private static final FlowRisk.Size SIZE = new FlowRisk.Size(30, 7, 23, 3, 2, 0);

    private static Row row(String level, String reason, String call) {
        return new Row("메뉴 > \"하위\" & <항목>", "거래", "설명\n둘째 줄", level, reason, "예", "높음", "의견", call, "M", "데이터 저장", SIZE);
    }

    @Test
    void whatIsWrittenIsReadBack() throws Exception {
        FlowRisk.Policy d = FlowRisk.Policy.defaults();
        List<FlowRisk.Item> items = new ArrayList<>(d.items());
        items.set(0, new FlowRisk.Item("branches", "분기", List.of(5, 15, 35), 30));
        items.set(5, new FlowRisk.Item("gaps", "판단 불가 호출", List.of(1, 2, 3), 5));
        FlowRisk.Policy p = new FlowRisk.Policy(items, 20, 55, 25, Map.of("H", "HHH", "M", "HML", "L", "MLL"), Map.of());
        RiskSheet.Notes notes = new RiskSheet.Notes(List.of(), Map.of("분기 수", Map.of("결정 근거", "근거", "제안 이유", "이유")), List.of(List.of("2026-12-29", "분기 가중치", "25", "30", "담당", "사유")), "평가한 사람", "2026-12-29");
        byte[] x = RiskSheetWriter.write("sys", 7, List.of(row("H", "금액이 틀림", "POST /a/save,/a/{id}/save"), row("", "", "GET /b")), p, notes, null);
        String out = System.getProperty("risk.sheet.out");
        if (out != null) {
            Files.write(Path.of(out), x);
        }
        RiskSheet s = RiskSheet.read(x);
        assertThat(RiskSheetService.differences(p, s)).isEmpty();
        assertThat(s.ratings()).containsExactly(new RiskSheet.Rating(1, "H", "금액이 틀림", "POST /a/save,/a/{id}/save"));
        assertThat(s.warnings()).isEmpty();

        RiskSheet.Notes back = RiskSheet.notes(x);
        assertThat(back.transactions()).hasSize(2).first().satisfies(m -> assertThat(m).containsEntry("메뉴", "메뉴 > \"하위\" & <항목>").containsEntry("하는 일", "설명\n둘째 줄").containsEntry("영향도", "높음").containsEntry("사용 빈도", "높음")
                .containsEntry("의견", "의견").containsEntry("호출 주소", "POST /a/save,/a/{id}/save"));
        assertThat(back.items().get("분기 수")).containsEntry("결정 근거", "근거").containsEntry("제안 이유", "이유");
        assertThat(back.history()).isEqualTo(notes.history());
        assertThat(back.evaluator()).isEqualTo("평가한 사람");
        assertThat(back.evaluatedOn()).isEqualTo("2026-12-29");
    }

    @Test
    void theRealWorkbookKeepsWhatPeopleWrote() throws Exception {
        Path file = Path.of("../docs/ontology/리스크기준표_검증거래목록.xlsx");
        org.junit.jupiter.api.Assumptions.assumeTrue(Files.isRegularFile(file));
        RiskSheet.Notes n = RiskSheet.notes(Files.readAllBytes(file));
        assertThat(n.transactions()).isNotEmpty().allSatisfy(t -> assertThat(t.get("호출 주소")).isNotBlank()).allSatisfy(t -> assertThat(t.get("판단 이유")).isNotBlank());
        assertThat(n.history()).isNotEmpty().allSatisfy(h -> assertThat(h.get(0)).matches("\\d{4}-\\d\\d-\\d\\d"));
    }

    private static Candidate flow(int i, String proposed, String menu) {
        return new Candidate("k" + i, i, "POST /api/v1/area" + i % 4 + "/x" + i + "/save", proposed, "", SIZE, "C#m", "", menu, "");
    }

    @Test
    void theChoiceIsEvenOverImpactsAndMenus() {
        List<Candidate> l = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            l.add(flow(i, i % 10 == 0 ? "H" : i % 5 == 1 ? "M" : "L", i % 3 == 0 ? "" : "메뉴" + i % 7 + " > 하위"));
        }
        List<Candidate> c = RiskSheetDraft.choose(l, 30);
        assertThat(c).hasSize(30).doesNotHaveDuplicates().isEqualTo(RiskSheetDraft.choose(l, 30));
        assertThat(c.stream().filter(x -> "H".equals(x.proposed()))).hasSize(10);
        assertThat(c.stream().filter(x -> "L".equals(x.proposed())).map(Candidate::menu).distinct()).hasSize(7).doesNotContain("");
        assertThat(RiskSheetDraft.choose(l.subList(0, 3), 30)).hasSize(3);
        assertThat(RiskSheetDraft.choose(l, 0)).isEmpty();
        assertThat(RiskSheetDraft.choose(l, Integer.MAX_VALUE)).containsExactlyInAnyOrderElementsOf(l);
    }

    @Test
    void namesComeFromTheMenuTheButtonAndTheAddress() {
        assertThat(RiskSheetDraft.name(flow(1, "H", "공지 > 공지 관리 외 2곳"))).isEqualTo("공지 관리 저장");
        assertThat(RiskSheetDraft.name(new Candidate("k", 1, "POST /a", "H", "", SIZE, "공지 등록", "", "", ""))).isEqualTo("공지 등록");
        assertThat(RiskSheetDraft.name(new Candidate("k", 1, "POST /a/plans/{id}/x", "H", "", SIZE, "", "", "계획", "계획 확정"))).isEqualTo("계획 [계획 확정]");
        assertThat(RiskSheetDraft.place(java.util.Set.of("심의 > 검수", "심의 > 의뢰", "심의 > 결과", "심의 > 현황"))).isEqualTo("심의 (4개 화면)");
        assertThat(RiskSheetDraft.place(java.util.Set.of("심의 > 검수", "공지 > 의뢰", "심의 > 결과", "심의 > 현황"))).isEqualTo("공통 기능 (4개 화면)");
        assertThat(RiskSheetDraft.name(flow(1, "H", "심의 (4개 화면)"))).isEqualTo("심의 저장");
        assertThat(RiskSheetDraft.name(flow(1, "H", "공통 기능 (4개 화면)"))).isEqualTo("area1 저장");
        assertThat(List.of(RiskSheetDraft.verb("DELETE /a/{id}"), RiskSheetDraft.verb("GET /a/{id}"), RiskSheetDraft.verb("POST /a/{id}/save-with-files"), RiskSheetDraft.verb("POST /a/{id}/period"))).containsExactly("삭제", "조회", "저장", "처리");
    }
}
