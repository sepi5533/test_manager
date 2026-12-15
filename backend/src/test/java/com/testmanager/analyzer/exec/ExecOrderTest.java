package com.testmanager.analyzer.exec;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Comparator;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.exec.service.ExecOrderService;

/** Default run order of a screen's functions (cpms 신고 대상자 관리: 8 functions). */
class ExecOrderTest {

    static String key(String method) {
        return "com.tyli.cpms.cpcl.sataplcnt.CpclSatAplcntController#" + method + "(T)";
    }

    @Test
    void functionsOfOneScreenRunListThenRegisterModifyExcelDelete() {
        List<String[]> fns = List.of(
                new String[] {"delete", "신고 대상자 관리 · 삭제"},
                new String[] {"exceldown", "신고 대상자 관리 · 엑셀 다운로드"},
                new String[] {"list", "신고 대상자 관리 · 목록 조회"},
                new String[] {"modify", "신고 대상자 관리 · 수정 화면"},
                new String[] {"regist", "신고 대상자 관리 · 등록 화면"},
                new String[] {"save", "신고 대상자 관리 · 저장"},
                new String[] {"targetTempEexceldown", "신고 대상자 관리 · 엑셀 다운로드 (targetTempEexceldown)"},
                new String[] {"view", "신고 대상자 관리 · 상세 조회"});
        List<String> order = fns.stream()
                .sorted(Comparator.comparingInt(f -> ExecOrderService.kind(key(f[0]), f[1]).rank()))
                .map(f -> f[0]).toList();
        assertThat(order).containsExactly("list", "view", "regist", "save", "modify", "exceldown", "targetTempEexceldown", "delete");
        assertThat(ExecOrderService.kind(key("updateSttus"), "상태 변경").label()).isEqualTo("상태 변경");
        assertThat(ExecOrderService.kind(key("update"), "수정").rank()).isGreaterThan(ExecOrderService.kind(key("modify"), "수정 화면").rank());
        // the method decides before the name: "등록" in a list screen's name does not make it a save
        assertThat(ExecOrderService.kind(key("list"), "신고 등록 목록").label()).isEqualTo("목록 조회");
    }
}
