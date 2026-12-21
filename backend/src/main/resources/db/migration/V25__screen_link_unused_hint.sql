-- Unused guess of an UNLINKED endpoint: the last fixed word of its URL (page-unit in /api/v1/auth/page-unit) occurs in
-- no screen source file, so not even a call the analyzer could not follow builds it. Null when not guessed.
ALTER TABLE TB_FE_ENDPOINT_LINK ADD (UNUSED_HINT VARCHAR2(500 CHAR));
COMMENT ON COLUMN TB_FE_ENDPOINT_LINK.UNUSED_HINT IS '미사용 추정 근거 (UNLINKED 중 URL의 마지막 고정 단어가 화면 소스 어디에도 없는 경우). 비어 있으면 추정 안 함';
