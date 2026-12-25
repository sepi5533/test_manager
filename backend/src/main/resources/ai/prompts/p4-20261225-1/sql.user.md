다음은 검증 포인트 단계 1개의 원래 SQL(마스킹됨)과 입력 파라미터 경로다. 이 단계가 처리된 결과를 확인하는 Oracle SELECT 문을 만들어라.
- 읽기 전용 SELECT 1문장만 쓴다. FROM 대상은 tables 안의 테이블만, DB 링크·딕셔너리 뷰·DBMS_ 패키지는 쓰지 않는다.
- 조건 값은 이름 바인드(:name)로만 쓰고, binds에 바인드 이름마다 원천을 정의한다: { "param": "params의 path" } 또는 { "literal": 값 }.
- 대상 행을 특정하는 키 조건을 반드시 넣는다. 테이블 전체를 읽는 쿼리는 만들지 않는다.
- expected는 { "rowCount": {"op":"=","value":1}, "columns": { "컬럼": {"eq": {"param": "..."}} | {"notNull": true} } } 형식이다.
- expectedText에는 기대 결과를 한국어 한 문장으로 쓴다.

<facts>
{{grounding}}
</facts>
