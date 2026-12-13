package com.testmanager.analyzer.exec.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TcRunnerSetPathTest {

    @Test
    void setsNestedExactOrTopLevel() {
        Map<String, Object> in = new HashMap<>();
        Map<String, Object> vo = new HashMap<>();
        in.put("vo", vo);
        in.put("a.b", 1);
        TcRunner.setPath(in, "vo.sortSn", 7);
        TcRunner.setPath(in, "a.b", 2);
        TcRunner.setPath(in, "x.y", 3);
        TcRunner.setPath(in, "plain", 4);
        assertThat(vo).containsEntry("sortSn", 7);
        assertThat(in).containsEntry("a.b", 2).containsEntry("x.y", 3).containsEntry("plain", 4);
    }
}
