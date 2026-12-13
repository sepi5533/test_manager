package com.testmanager.system;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Web-layer test: runs without Oracle (mapper is mocked). */
@WebMvcTest(SystemController.class)
class SystemControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    SystemMapper systemMapper;

    @Test
    void ping() throws Exception {
        mockMvc.perform(get("/api/system/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void dbUp() throws Exception {
        given(systemMapper.selectDbStatus())
                .willReturn(new DbStatus(LocalDateTime.now(), "TESTMGR", "FREEPDB1"));

        mockMvc.perform(get("/api/system/db"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user").value("TESTMGR"))
                .andExpect(jsonPath("$.pdb").value("FREEPDB1"));
    }

    @Test
    void dbDown() throws Exception {
        given(systemMapper.selectDbStatus()).willThrow(new IllegalStateException("no db"));

        mockMvc.perform(get("/api/system/db"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value("DOWN"));
    }
}
