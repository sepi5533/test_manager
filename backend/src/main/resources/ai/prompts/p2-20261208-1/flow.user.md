다음은 진입점 1개에서 시작한 호출 흐름의 단계 목록이다(desc는 단계별 요약, ui는 이 흐름을 부르는 메뉴·화면).
흐름 이름(flow_title)과 요약(flow_summary)을 쓰고, 연속된 단계를 업무 구간(phases)으로 나누어라.
구간은 겹치지 않게 from_seq~to_seq로 chunk.fromSeq부터 chunk.toSeq까지 전체 단계를 빠짐없이 덮어야 한다.
흐름 맥락에서 단계의 검증 포인트 판정이 desc와 달라야 하는 경우에만 step_notes에 적어라(없으면 빈 배열).

<facts>
{{grounding}}
</facts>
