package com.testmanager.analyzer.frontend;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

import com.testmanager.analyzer.common.Texts;
import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.adapter.FrontendAdapter;
import com.testmanager.analyzer.frontend.adapter.FrontendConfig;
import com.testmanager.analyzer.frontend.adapter.FrontendInventory;
import com.testmanager.analyzer.frontend.adapter.ScreenExtraction;
import com.testmanager.analyzer.frontend.link.BackendModel;
import com.testmanager.analyzer.frontend.link.DecisionApplier;
import com.testmanager.analyzer.frontend.link.FrontendLinker;
import com.testmanager.analyzer.frontend.link.UrlNormalizer;
import com.testmanager.analyzer.frontend.menu.MenuSource;
import com.testmanager.analyzer.frontend.model.MenuFact;
import com.testmanager.analyzer.frontend.model.ScreenFact;
import com.testmanager.analyzer.frontend.model.UserDecision;
import com.testmanager.analyzer.frontend.model.ViewResolveFact;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * The three frontend stages of a RUN (design 3.2) as pure logic: the pipeline persists after each
 * stage, tests call them in a row.
 * <ol>
 * <li>{@link #scan} FE_SCANNED: inventory, adapter settings, screens and screen types, menus;</li>
 * <li>{@link #parse} FE_PARSED: elements, events, calls, relations; controller view returns;</li>
 * <li>{@link #link} FE_LINKED: matching, closure, 표1/표2, decisions.</li>
 * </ol>
 */
public class FrontendAnalyzer {

    private final AnalyzerProperties.Frontend settings;
    private final List<FrontendAdapter> adapters;
    private final Map<String, FrontendAdapter> active = new LinkedHashMap<>();

    public FrontendAnalyzer(AnalyzerProperties.Frontend settings, List<FrontendAdapter> adapters) {
        this.settings = settings;
        this.adapters = adapters;
    }

    public static FrontendInventory inventory(Path root, List<String> excludeDirs, Charset fallback) throws IOException {
        return FrontendInventory.scan(root, Set.copyOf(excludeDirs), fallback);
    }

    public void scan(FrontendFacts facts, FrontendInventory inv, MenuSource menus, List<UserDecision> decisions,
                     LongSupplier ids, IssueCollector issues) {
        for (FrontendAdapter a : adapters) {
            if (!a.supports(inv)) {
                continue;
            }
            active.put(a.techType(), a);
            FrontendConfig cfg = a.readConfig(inv, issues);
            facts.configs.put(a.techType(), cfg);
            facts.screens.addAll(a.discoverScreens(inv, cfg, ids, issues));
        }
        facts.decisions = new DecisionApplier(decisions);
        facts.decisions.applyScreenTypes(facts.screens);
        if (menus != null) {
            Map<String, MenuFact> unique = new LinkedHashMap<>();
            for (MenuFact m : menus.load(issues)) {
                unique.putIfAbsent(m.getMenuId(), m);
            }
            facts.menus.addAll(unique.values());
        }
        facts.decisions.applyMenus(facts.menus);
        Set<String> ctx = new LinkedHashSet<>(settings.getContextPaths());
        facts.configs.values().forEach(c -> ctx.addAll(c.getContextPaths()));
        for (MenuFact m : facts.menus) {
            if (m.getEntryUrl() != null) {
                m.setEntryUrlNorm(Texts.cut(UrlNormalizer.normalize(m.getEntryUrl(), ctx).norm(), 1000));
            }
        }
        Map<String, Integer> byTech = new HashMap<>();
        facts.screens.forEach(s -> byTech.merge(s.getTechType(), 1, Integer::sum));
        facts.stats.put("feAdapters", List.copyOf(active.keySet()));
        facts.stats.put("feScreens", byTech);
        facts.stats.put("feMenus", facts.menus.size());
        facts.configs.forEach((k, c) -> facts.stats.put("feViewConfig" + k, c.getViewConfigSource()));
    }

    public void parse(FrontendFacts facts, FrontendInventory inv, List<ViewResolveFact> viewResolves, LongSupplier ids,
                      IssueCollector issues) {
        for (ScreenFact s : facts.screens) {
            FrontendAdapter a = active.get(s.getTechType());
            if (a == null) {
                continue;
            }
            List<ScreenFact> same = facts.screens.stream().filter(x -> x.getTechType().equals(s.getTechType())).toList();
            ScreenExtraction x = a.extract(s, same, inv, facts.configs.get(s.getTechType()), ids, issues);
            facts.elements.addAll(x.elements());
            facts.events.addAll(x.events());
            facts.calls.addAll(x.calls());
            facts.rels.addAll(x.rels());
        }
        if (viewResolves != null) {
            facts.viewResolves.addAll(viewResolves);
        }
        FrontendLinker.resolveViewTargets(facts);
        facts.stats.put("feElements", facts.elements.size());
        facts.stats.put("feEvents", facts.events.size());
        facts.stats.put("feCallsExtracted", facts.calls.size());
        facts.stats.put("feScreenRels", facts.rels.size());
        facts.stats.put("feViewResolves", facts.viewResolves.size());
        facts.stats.put("feScreensPartial", facts.screens.stream().filter(s -> !"OK".equals(s.getParseStatus())).count());
    }

    public void link(FrontendFacts facts, BackendModel backend, IssueCollector issues) {
        new FrontendLinker(settings).link(facts, backend, null, issues);
    }
}
