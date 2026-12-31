package com.testmanager.analyzer.system;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.menu.MenuRows;
import com.testmanager.analyzer.frontend.menu.SqlInsertReader;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.system.rule.RuleCatalog;
import com.testmanager.analyzer.system.rule.SettingsTree;

import tools.jackson.databind.node.ObjectNode;

/** system_info_manager phase 2: rule catalog, settings merge, secret cipher, FILE_SQL menu reading. */
class SystemSettingsUnitTest {

    @Test
    void catalogChecksTypesAndRefusesUnknownOrMenuKeys() {
        RuleCatalog.Rule paths = RuleCatalog.editable("frontend.common-paths");
        assertThat(RuleCatalog.check(paths, SettingsTree.parse("[\"cocm/**\"]"))).isNull();
        assertThat(RuleCatalog.check(paths, SettingsTree.parse("\"cocm/**\""))).isNotNull();
        assertThat(RuleCatalog.check(paths, SettingsTree.parse("[\"\"]"))).isNotNull();
        assertThatThrownBy(() -> RuleCatalog.editable("no.such.key")).hasMessageContaining("no.such.key");
        assertThatThrownBy(() -> RuleCatalog.editable("frontend.menu.order-rule")).isNotNull();
    }

    @Test
    void targetRulesCheckTheirKeysAndValues() {
        RuleCatalog.Rule jobs = RuleCatalog.editable("entry.interfaces");
        assertThat(RuleCatalog.check(jobs, SettingsTree.parse("{\"BatchJob#execute\":\"BATCH\"}"))).isNull();
        assertThat(RuleCatalog.check(jobs, SettingsTree.parse("{\"BatchJob#execute\":\"JOB\"}"))).isNotNull();
        assertThat(RuleCatalog.check(jobs, SettingsTree.parse("{\"BatchJob\":\"BATCH\"}"))).isNotNull();
        RuleCatalog.Rule calls = RuleCatalog.editable("external.calls");
        assertThat(RuleCatalog.check(calls, SettingsTree.parse("{\"SmsClient\":\"EXT_IF\"}"))).isNull();
        assertThat(RuleCatalog.check(calls, SettingsTree.parse("{\"SmsClient\":\"INTERNAL\"}"))).isNotNull();

        // a rule added by a system keeps the defaults
        ObjectNode tree = SettingsTree.toTree(new AnalyzerProperties());
        SettingsTree.merge(tree, "entry.interfaces", SettingsTree.parse("{\"BatchJob#execute\":\"BATCH\"}"), "APPEND");
        assertThat(SettingsTree.fromTree(tree).getEntry().getInterfaces()).containsEntry("BatchJob#execute", "BATCH")
                .containsEntry("ApplicationRunner#run", "STARTUP");
    }

    @Test
    void appendMergesListsAndMapsReplaceOverwrites() {
        ObjectNode tree = SettingsTree.toTree(new AnalyzerProperties());
        SettingsTree.merge(tree, "frontend.common-paths", SettingsTree.parse("[\"a/**\"]"), "APPEND");
        SettingsTree.merge(tree, "frontend.common-paths", SettingsTree.parse("[\"a/**\",\"b/**\"]"), "APPEND");
        assertThat(SettingsTree.fromTree(tree).getFrontend().getCommonPaths()).containsExactly("a/**", "b/**");

        SettingsTree.merge(tree, "frontend.common-paths", SettingsTree.parse("[\"c/**\"]"), "REPLACE");
        assertThat(SettingsTree.fromTree(tree).getFrontend().getCommonPaths()).containsExactly("c/**");

        SettingsTree.merge(tree, "frontend.common-controllers", SettingsTree.parse("{\"FindController\":\"찾기\"}"), "APPEND");
        assertThat(SettingsTree.fromTree(tree).getFrontend().getCommonControllers()).containsEntry("FindController", "찾기");
    }

    @Test
    void legacyRulesRestoreTheFormerGlobals() {
        AnalyzerProperties now = new AnalyzerProperties();
        assertThat(now.getFrontend().getCommonPaths()).isEmpty();
        AnalyzerProperties old = com.testmanager.analyzer.system.rule.LegacyRules.apply(now);
        assertThat(old.getFrontend().getCommonPaths()).contains("cocm/**");
        assertThat(old.getFrontend().getCommonControllers()).containsKey("FindController");
        assertThat(old.getFrontend().getJsp().getViewConventions()).singleElement()
                .satisfies(c -> assertThat(c.getBaseClass()).isEqualTo("GenericController"));
        assertThat(old.getCharsetFallback()).isEqualTo("MS949");
        assertThat(now.getFrontend().getCommonPaths()).isEmpty(); // input untouched
    }

    @Test
    void directDbAccountNeverPrintsThePassword() {
        var t = com.testmanager.analyzer.workbench.TargetSqlService.Target.direct("jdbc:oracle:thin:@//h:1521/S", "u1", "s3cret");
        assertThat(t.toString()).doesNotContain("s3cret").contains("u1");
        assertThat(t.label()).doesNotContain("s3cret");
        var s = new SystemMenuSourceService.Settings("DB_QUERY", null, "SELECT 1 FROM DUAL", null, null, null, null, List.of(), "TREE", "Y",
                "jdbc:oracle:thin:@//h:1521/S", "u1", "s3cret", null);
        assertThat(s.toString()).doesNotContain("s3cret");
    }

    @Test
    void hashIgnoresKeyOrder() {
        assertThat(SettingsTree.hash(SettingsTree.parse("{\"a\":1,\"b\":[1,2]}")))
                .isEqualTo(SettingsTree.hash(SettingsTree.parse("{\"b\":[1,2],\"a\":1}")))
                .hasSize(64);
    }

    @Test
    void cipherRoundTripsAndPassesLegacyPlainText() {
        SecretCipher c = SecretCipher.withKey(new byte[32]);
        String enc = c.encrypt("p@ss 비밀");
        assertThat(enc).startsWith(SecretCipher.PREFIX).doesNotContain("p@ss");
        assertThat(c.encrypt("p@ss 비밀")).isNotEqualTo(enc); // random IV
        assertThat(c.decrypt(enc)).isEqualTo("p@ss 비밀");
        assertThat(c.decrypt("plain")).isEqualTo("plain");
        byte[] other = new byte[32];
        other[0] = 1;
        assertThatThrownBy(() -> SecretCipher.withKey(other).decrypt(enc)).isNotNull();
    }

    @Test
    void fileSqlReadsCpmsInsertsJoinsUrlAndLabelsTypes() {
        String sql = """
                -- menu
                INSERT INTO CPMS.TB_COSY_MENU (MENU_ID, UPPER_MENU_ID, MENU_NM, SORT_SN, MENU_TY_CD_ID, USE_AT)
                VALUES ('M1', NULL, '시스템', 1, 'COM_005_001', 'Y');
                INSERT INTO CPMS.TB_COSY_MENU (MENU_ID, UPPER_MENU_ID, MENU_NM, SORT_SN, MENU_TY_CD_ID, USE_AT)
                VALUES ('M2', 'M1', '사용자 ''관리''', 2, 'COM_005_001', 'Y');
                INSERT INTO TB_COSY_MENU_RSC (MENU_ID, RSC_ID, MAIN_AT) VALUES ('M2', 'R1', 'Y'), ('M2', 'R2', 'N');
                INSERT INTO TB_COSY_RSC (RSC_ID, RSC_PTTRN, USE_AT) VALUES ('R1', '/cosy/user/list.do', 'Y'), ('R2', '/x.do', 'Y');
                """;
        Map<String, SqlInsertReader.Table> tables = new LinkedHashMap<>();
        SqlInsertReader.read(sql, "INSERT_MENU.sql", tables);
        assertThat(tables).containsKeys("TB_COSY_MENU", "TB_COSY_MENU_RSC", "TB_COSY_RSC");
        assertThat(tables.get("TB_COSY_MENU").rows()).hasSize(2);
        assertThat(tables.get("TB_COSY_MENU").rows().get(1)).containsEntry("MENU_NM", "사용자 '관리'");
        assertThat(tables.get("TB_COSY_MENU").rows().get(0)).containsEntry("UPPER_MENU_ID", null);
        assertThat(MenuRows.guessMenuTable(tables)).isEqualTo("TB_COSY_MENU");

        Map<String, Object> join = new HashMap<>(Map.of("linkTable", "TB_COSY_MENU_RSC", "linkKeyColumn", "RSC_ID",
                "linkFilter", Map.of("MAIN_AT", "Y"), "targetTable", "TB_COSY_RSC", "urlColumn", "RSC_PTTRN",
                "targetFilter", Map.of("USE_AT", "Y")));
        List<Map<String, String>> rows = MenuRows.joinUrls(tables.get("TB_COSY_MENU").rows(), tables, MenuRows.UrlJoin.of(join));
        List<MenuFact> menus = MenuRows.toMenus(rows, Map.of("MENU_TYPE", "MENU_TY_CD_ID"), Map.of("COM_005_001", "시스템관리"), "FILE_SQL", null);

        MenuFact user = menus.stream().filter(m -> m.getMenuId().equals("M2")).findFirst().orElseThrow();
        assertThat(user.getParentMenuId()).isEqualTo("M1");
        assertThat(user.getEntryUrl()).isEqualTo("/cosy/user/list.do");
        assertThat(user.getMenuType()).isEqualTo("시스템관리");
        assertThat(user.getSourceRowNo()).isEqualTo(2);
        assertThat(MenuRows.check(menus)).containsEntry("total", 2).containsEntry("withEntryUrl", 1L);
    }

    /** RSC_PTTRN is read as the entry URL; a parent menu without a screen is not reported, a leaf without a URL is. */
    @Test
    void onlyLeafMenusAreMissingAnEntryUrl() {
        List<Map<String, String>> rows = new java.util.ArrayList<>();
        for (String[] r : new String[][] {{"P", null, null}, {"A", "P", "/a/list.do"}, {"B", "P", null}}) {
            Map<String, String> m = new java.util.LinkedHashMap<>();
            m.put("MENU_ID", r[0]);
            m.put("MENU_NM", "menu " + r[0]);
            m.put("UPPER_MENU_ID", r[1]);
            m.put("RSC_PTTRN", r[2]);
            rows.add(m);
        }
        Map<String, Object> c = MenuRows.check(MenuRows.toMenus(rows, null, Map.of(), "DB_QUERY", null));
        assertThat(c).containsEntry("withEntryUrl", 1L).containsEntry("leaves", 2).containsEntry("leavesWithoutUrl", 1);
        assertThat(c.get("leavesWithoutUrlExamples")).isEqualTo(List.of("menu B (B)"));

        // exported, filled in and read back: only the leaf is marked, the mark itself is ignored
        String csv = MenuRows.exportCsv(MenuRows.toMenus(rows, null, Map.of(), "DB_QUERY", null));
        assertThat(csv.lines().filter(l -> l.endsWith("ENTRY_URL 입력 필요")).toList()).hasSize(1).allMatch(l -> l.startsWith("B,"));
        List<MenuFact> back = MenuRows.toMenus(MenuRows.csvRows(csv.replace("menu B,,", "menu B,/b/list.do,")), null, Map.of(), "FILE_CSV", null);
        assertThat(back).extracting(MenuFact::getMenuId).containsExactly("P", "A", "B");
        assertThat(back.get(0).getEntryUrl()).isNull();
        assertThat(back.get(2).getEntryUrl()).isEqualTo("/b/list.do");
        assertThat(MenuRows.check(back)).containsEntry("leavesWithoutUrl", 0);
    }

    @Test
    void everyCatalogRuleHasHelp() {
        for (var r : com.testmanager.analyzer.system.rule.RuleCatalog.all()) {
            org.junit.jupiter.api.Assertions.assertNotNull(r.view().get("help"), "help missing: " + r.key());
        }
    }
}
