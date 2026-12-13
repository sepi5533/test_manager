-- Screen link of backend endpoints: whether a screen really calls an endpoint (a button or event of a screen reaches the
-- URL, possibly through JS functions), only defines it (the URL sits in a JS function nothing calls) or never mentions
-- it. Written by the frontend analysis (FE_LINKED) per FRONTEND/FULL RUN; the backend RUN is not changed. The process
-- flows are split into screen flows (LINKED) and backend-only flows (DEFINED_ONLY, UNLINKED, non-REST entries).

CREATE TABLE TB_FE_ENDPOINT_LINK (
    FE_RUN_ID           NUMBER(19)          NOT NULL,
    BE_RUN_ID           NUMBER(19)          NOT NULL,
    METHOD_ID           NUMBER(19)          NOT NULL,
    URL_PATH            VARCHAR2(1000 CHAR),
    LINK_STATUS         VARCHAR2(12)        NOT NULL,
    LINKED_REFS         NUMBER(6)           DEFAULT 0 NOT NULL,
    DEFINED_REFS        NUMBER(6)           DEFAULT 0 NOT NULL,
    TRIGGER_TEXT        VARCHAR2(500 CHAR),
    SCREEN_FILE         VARCHAR2(1000 CHAR),
    EVIDENCE_JSON       JSON,
    REG_DT              TIMESTAMP           DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT PK_FE_EP_LINK PRIMARY KEY (FE_RUN_ID, METHOD_ID),
    CONSTRAINT FK_FE_EP_LINK_FE FOREIGN KEY (FE_RUN_ID) REFERENCES TB_ANALYSIS_RUN (RUN_ID) ON DELETE CASCADE,
    CONSTRAINT FK_FE_EP_LINK_BE FOREIGN KEY (BE_RUN_ID) REFERENCES TB_ANALYSIS_RUN (RUN_ID) ON DELETE CASCADE,
    CONSTRAINT FK_FE_EP_LINK_METHOD FOREIGN KEY (METHOD_ID) REFERENCES TB_SRC_METHOD (METHOD_ID) ON DELETE CASCADE,
    CONSTRAINT CK_FE_EP_LINK_STATUS CHECK (LINK_STATUS IN ('LINKED', 'DEFINED_ONLY', 'UNLINKED'))
);
CREATE INDEX IX_FE_EP_LINK_BE ON TB_FE_ENDPOINT_LINK (BE_RUN_ID, FE_RUN_ID);
CREATE INDEX IX_FE_EP_LINK_METHOD ON TB_FE_ENDPOINT_LINK (METHOD_ID);

COMMENT ON TABLE TB_FE_ENDPOINT_LINK IS '백엔드 엔드포인트의 화면 연결 판정 (화면 분석 RUN별)';
COMMENT ON COLUMN TB_FE_ENDPOINT_LINK.LINK_STATUS IS 'LINKED 화면 버튼·이벤트·메뉴에서 호출 / DEFINED_ONLY 호출되지 않는 JS 함수 안에만 있음 / UNLINKED 화면 소스에 없음';
COMMENT ON COLUMN TB_FE_ENDPOINT_LINK.TRIGGER_TEXT IS '대표 호출 근거 (버튼 문구, 메뉴 경로, JS 함수 경로)';
COMMENT ON COLUMN TB_FE_ENDPOINT_LINK.EVIDENCE_JSON IS '근거 목록 [{file,line,status,function,trigger,chain}]';

-- interface systems (EAI, FEP and other external interfaces) have no screens: backend-only process flows
ALTER TABLE TB_SYS_SYSTEM DROP CONSTRAINT CK_SYS_TYPE;
ALTER TABLE TB_SYS_SYSTEM ADD CONSTRAINT CK_SYS_TYPE
    CHECK (SYSTEM_TYPE IN ('WEB_SSR', 'WEB_SPA', 'API', 'BATCH', 'MIXED', 'EAI', 'FEP', 'INTERFACE'));
COMMENT ON COLUMN TB_SYS_SYSTEM.SYSTEM_TYPE IS 'WEB_SSR 서버 렌더링 웹 / WEB_SPA 화면·API 분리 / API 전용 / BATCH 배치 / MIXED 혼합 / EAI 연계 / FEP 대외 전문 / INTERFACE 기타 대외 인터페이스';

-- test scenario kind: SCREEN (screen scenario) or BACKEND (backend API test of an endpoint no screen calls)
ALTER TABLE TEST_SCENARIO_MASTER ADD (TEST_KIND VARCHAR2(10));
ALTER TABLE TEST_SCENARIO_MASTER ADD CONSTRAINT CK_TS_KIND CHECK (TEST_KIND IS NULL OR TEST_KIND IN ('SCREEN', 'BACKEND'));
COMMENT ON COLUMN TEST_SCENARIO_MASTER.TEST_KIND IS 'SCREEN 화면 시나리오 / BACKEND 화면 미적용 백엔드 API 테스트';
