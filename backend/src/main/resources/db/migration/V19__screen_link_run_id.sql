-- The result-table catalog (workbench statistics, table browser) reads every table by RUN_ID: the judging frontend RUN.
ALTER TABLE TB_FE_ENDPOINT_LINK ADD (RUN_ID NUMBER(19) GENERATED ALWAYS AS (FE_RUN_ID + 0) VIRTUAL);
COMMENT ON COLUMN TB_FE_ENDPOINT_LINK.RUN_ID IS '= FE_RUN_ID (판정한 화면 분석 RUN, 분석 결과 조회용)';
