-- MyBatis SQL 템플릿: <include>를 풀고 동적 태그(<if>/<choose>/<foreach> ...)는 그대로 둔 문장 XML.
-- 테스트 실행 시 TC 입력값으로 실제 실행될 SQL을 만들어, 조회 조건에 맞는 데이터가 있는지 확인하고 입력값을 맞추는 데 쓴다.
ALTER TABLE TB_SQL_STMT ADD (TEMPLATE_SQL CLOB);
COMMENT ON COLUMN TB_SQL_STMT.TEMPLATE_SQL IS 'MyBatis 템플릿 (include 전개, 동적 태그 유지 XML) — 실행 시 입력값으로 렌더링';
