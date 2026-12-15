-- Run order of the scenarios of one screen (menu): 조회 → 등록 → 수정 → 엑셀 → 삭제 …
-- A run sorts its TCs by screen, then by this order (null: the default order by function kind).
ALTER TABLE TEST_SCENARIO_MASTER ADD (EXEC_ORDER NUMBER(6));
COMMENT ON COLUMN TEST_SCENARIO_MASTER.EXEC_ORDER IS '같은 화면(메뉴) 안의 실행 순서 (1부터, 미지정이면 기능 종류 기본 순서)';
