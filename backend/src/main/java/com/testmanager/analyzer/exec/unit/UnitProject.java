package com.testmanager.analyzer.exec.unit;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.exec.engine.DbSnapshot;
import com.testmanager.analyzer.system.rule.EffectiveSettingsResolver;

/** Runs unit cases of a registered system: finds its folder and rules. */
@Component
public class UnitProject {

    private final UnitRunner runner;
    private final EffectiveSettingsResolver settings;
    private final NamedParameterJdbcTemplate jdbc;
    private final AnalyzerProperties props;

    public UnitProject(UnitRunner runner, EffectiveSettingsResolver settings, NamedParameterJdbcTemplate jdbc, AnalyzerProperties props) {
        this.runner = runner;
        this.settings = settings;
        this.jdbc = jdbc;
        this.props = props;
    }

    public Path workDir(String kind) {
        return Path.of(props.getWorkspaceDir(), "unit", kind, UUID.randomUUID().toString()).toAbsolutePath();
    }

    /** @param keep false: the folder with the test source and the result is removed again */
    public Map<String, Object> run(String code, List<UnitCase> cases, Path out, boolean keep) {
        AnalyzerProperties.Target rules = rules(code);
        Path dir = dirOrNull(code);
        if (dir == null) {
            throw new UnitRunner.Unavailable("대상 시스템의 폴더를 읽을 수 없음. 시스템 규칙 target.unit-project-dir에 빌드한 폴더를 적으세요");
        }
        try {
            // a draft keeps the real values: they are the expected result, shown masked where it is stored as evidence
            return runner.run(dir, rules.getUnitClasspath(), cases, keep ? DbSnapshot.globs(rules.getMaskColumns()) : k -> false, out);
        } finally {
            if (!keep) {
                org.springframework.util.FileSystemUtils.deleteRecursively(out.toFile());
            }
        }
    }

    /** Folder of the rule, else of the latest analyzed backend source; null when it cannot be read here. */
    public Path dirOrNull(String code) {
        String d = rules(code).getUnitProjectDir();
        if (d == null || d.isBlank()) {
            d = jdbc.queryForList("SELECT SOURCE_PATH FROM TB_ANALYSIS_RUN WHERE PROJECT_CODE = :c AND STATUS = 'COMPLETED' AND SOURCE_KIND <> 'FRONTEND' "
                    + "AND SOURCE_PATH IS NOT NULL ORDER BY RUN_ID DESC FETCH FIRST 1 ROWS ONLY", Map.of("c", code), String.class).stream().findFirst().orElse(null);
        }
        return d == null || !Files.isDirectory(Path.of(d)) ? null : Path.of(d);
    }

    private AnalyzerProperties.Target rules(String code) {
        return settings.resolve(code, null, null).settings().getTarget();
    }
}
