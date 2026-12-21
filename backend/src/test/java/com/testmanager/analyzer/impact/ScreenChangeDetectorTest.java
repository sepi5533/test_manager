package com.testmanager.analyzer.impact;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.impact.ChangeDetector.Change;
import com.testmanager.analyzer.impact.ScreenChangeDetector.CallRow;
import com.testmanager.analyzer.impact.ScreenChangeDetector.ElementRow;
import com.testmanager.analyzer.impact.ScreenChangeDetector.FeSnapshot;
import com.testmanager.analyzer.impact.ScreenChangeDetector.MenuRow;
import com.testmanager.analyzer.impact.ScreenChangeDetector.ScreenRow;

class ScreenChangeDetectorTest {

    private static ElementRow button(long id, long screen, String label, int line) {
        return new ElementRow(id, screen, "BUTTON", "button", null, null, null, null, label, label, false, null, "src/A.tsx", line);
    }

    private static ElementRow input(long id, long screen, String name, boolean required, int line) {
        return new ElementRow(id, screen, "INPUT", "input", null, name, null, "text", null, null, required, null, "src/A.tsx", line);
    }

    @Test
    void screenChangesAreFoundByKeysThatSurviveLineMoves() {
        FeSnapshot base = new FeSnapshot(
                List.of(new ScreenRow(1, "h1", "REACT:src/A.tsx", "목록", "src/A.tsx", "/a", "c1"),
                        new ScreenRow(2, "h2", "REACT:src/Old.tsx", "옛 화면", "src/Old.tsx", "/old", "c2")),
                List.of(button(10, 1, "저장", 10), button(11, 1, "삭제", 12), input(12, 1, "title", false, 8)),
                List.of(new CallRow(20, 1, "CLICK:onSave", "POST", "/api/a", "MATCHED", "k#save", "POST /api/a  A.save()", "src/A.tsx", 30),
                        new CallRow(21, 1, "LOAD:useEffect", "GET", "/api/a", "MATCHED", "k#list", "GET /api/a  A.list()", "src/A.tsx", 5)),
                List.of(new MenuRow("M1", "목록", "/a", "Y")), Map.of(1L, Set.of("src/A.tsx", "src/api.ts")));
        FeSnapshot cur = new FeSnapshot(
                List.of(new ScreenRow(101, "h1", "REACT:src/A.tsx", "목록", "src/A.tsx", "/list", "c1x"),
                        new ScreenRow(103, "h3", "REACT:src/New.tsx", "새 화면", "src/New.tsx", "/new", "c3")),
                // lines moved by 5; the delete button is gone; the input became required; a print button appeared
                List.of(button(110, 101, "저장", 15), input(112, 101, "title", true, 13), button(113, 101, "인쇄", 20)),
                List.of(new CallRow(120, 101, "CLICK:onSave", "POST", "/api/a", "NO_HANDLER", null, null, "src/A.tsx", 35),
                        new CallRow(121, 101, "LOAD:useEffect", "GET", "/api/a", "MATCHED", "k#list", "GET /api/a  A.list()", "src/A.tsx", 9),
                        new CallRow(122, 101, "CLICK:onPrint", "GET", "/api/a/print", "UNRESOLVED", null, null, "src/A.tsx", 40)),
                List.of(new MenuRow("M1", "목록 조회", "/list", "Y"), new MenuRow("M2", "새 메뉴", "/new", "Y")),
                Map.of(101L, Set.of("src/A.tsx", "src/api.ts")));

        List<Change> cs = ScreenChangeDetector.detect(base, cur, Set.of("src/api.ts", "src/New.tsx"));

        assertThat(cs).extracting(c -> c.objType() + " " + c.changeType() + " " + c.objName()).containsExactlyInAnyOrder(
                "SCREEN MODIFIED 목록", "SCREEN ADDED 새 화면", "SCREEN REMOVED 옛 화면",
                "ROUTE MODIFIED 목록",
                "ELEMENT REMOVED 목록 › 삭제", "ELEMENT MODIFIED 목록 › title", "ELEMENT ADDED 목록 › 인쇄",
                "FE_CALL MODIFIED 목록 › POST /api/a", "FE_CALL ADDED 목록 › GET /api/a/print",
                "MENU MODIFIED 목록 조회", "MENU ADDED 새 메뉴");
        // a screen whose files changed is a SOURCE change; one whose files are all the same only differs in the analysis
        assertThat(cs).filteredOn(c -> "SCREEN".equals(c.objType()) && "REMOVED".equals(c.changeType()))
                .extracting(Change::origin).containsExactly("ANALYZER");
        assertThat(cs).filteredOn(c -> "ELEMENT".equals(c.objType()) && "MODIFIED".equals(c.changeType()))
                .extracting(Change::detail).containsExactly("필수 N → Y");
        Change lost = cs.stream().filter(c -> "FE_CALL".equals(c.objType()) && "MODIFIED".equals(c.changeType())).findFirst().orElseThrow();
        assertThat(lost.detailJson()).containsEntry("matchBefore", "MATCHED").containsEntry("matchAfter", "NO_HANDLER");
        assertThat(lost.origin()).isEqualTo("SOURCE");
    }

    @Test
    void sameIdentityTwiceGetsASequence() {
        Map<Long, String> keys = ScreenChangeDetector.stableKeys(List.of(button(2, 1, "확인", 20), button(1, 1, "확인", 10), button(3, 2, "확인", 5)));
        assertThat(keys).containsEntry(1L, "BUTTON:label=확인").containsEntry(2L, "BUTTON:label=확인#2").containsEntry(3L, "BUTTON:label=확인");
    }
}
