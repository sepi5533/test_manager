package com.testmanager.analyzer.system.unit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.system.unit.FunctionUnitService.Draft;
import com.testmanager.analyzer.system.unit.FunctionUnitService.Entry;
import com.testmanager.analyzer.system.unit.FunctionUnitService.Module;

class FunctionUnitUnitTest {

    private static Entry rest(long id, String cls, String url) {
        return new Entry(id, cls, "m" + id, "REST", "GET", url, null);
    }

    @Test
    void apiUnitsWithoutModulesGroupByUrlHead() {
        List<Draft> units = FunctionUnitService.apiUnits(List.of(
                rest(1, "a.OrderController", "/api/order/list"),
                rest(2, "a.OrderController", "/api/order/save"),
                rest(3, "a.UserController", "/api/user/1/detail"),
                new Entry(4, "a.Job", "run", "BATCH", null, null, null)), List.of());
        assertThat(units).extracting(Draft::key).containsExactly("/api/order", "/api/user");
        assertThat(units.get(0).entries()).containsExactly(1L, 2L);
        assertThat(units.get(0).name()).contains("OrderController");
    }

    @Test
    void apiUnitsWithModulesGroupByModuleAndController() {
        List<Module> modules = List.of(new Module("cosy", "시스템관리", "/cosy", "com.x.cosy", 1), new Module("cobz", "공통업무", null, "com.x.cobz", 2));
        List<Draft> units = FunctionUnitService.apiUnits(List.of(
                rest(1, "com.x.cobz.FaqController", "/cobz/faq/list.do"),
                rest(2, "com.x.cosy.CodeController", "/cosy/code/list.do"),
                rest(3, "com.x.cosy.CodeController", "/cosy/code/save.do"),
                rest(4, "com.y.Other", "/etc/a.do")), modules);
        assertThat(units).extracting(Draft::moduleCode).containsExactly("cosy", "cobz", null);
        assertThat(units.get(0).name()).isEqualTo("시스템관리 > CodeController");
        assertThat(units.get(0).entryKey()).isEqualTo("/cosy/code");
        assertThat(units.get(2).name()).startsWith("(모듈 없음)");
    }

    @Test
    void jobUnitsOnePerBatchEntry() {
        List<Draft> jobs = FunctionUnitService.jobUnits(List.of(
                new Entry(9, "b.CloseJob", "execute", "QUARTZ", null, null, "0 0 1 * * ?"),
                new Entry(8, "a.SendTasklet", "execute", "BATCH", null, null, null),
                rest(1, "a.C", "/x")), List.of());
        assertThat(jobs).extracting(Draft::name).containsExactly("SendTasklet.execute", "CloseJob.execute [0 0 1 * * ?]");
    }

    @Test
    void urlHeadKeepsTwoSegmentsBeforeTheAction() {
        assertThat(FunctionUnitService.urlHead("/cosy/code/list.do?x=1", "C")).isEqualTo("/cosy/code");
        assertThat(FunctionUnitService.urlHead("/health", "C")).isEqualTo("/health");
        assertThat(FunctionUnitService.urlHead(null, "C")).isEqualTo("(URL 없음) C");
    }
}
