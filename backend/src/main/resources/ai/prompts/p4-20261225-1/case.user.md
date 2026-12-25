다음은 확정된 업무 흐름 1개의 사실과 규칙으로 만든 TC 후보(candidates)다. refined와 added를 채워라.

[refined] 후보 다듬기
- candidates의 후보마다 1건씩, 순서대로 빠짐없이 쓴다. candidate에는 그 후보의 id를 쓴다.
- name은 업무 용어로 60자 이내로 쓴다. 후보가 확인하는 조건(누락, 초과, 중복 등)은 바꾸지 않는다.
- purpose는 "어떤 조건에서 무엇이 되는지 확인" 형태로 쓴다.

[added] 빠진 조건 추가
- params와 branches를 하나씩 보며, 아래 조건이 사실에 있는데 후보에 없으면 추가한다. 한 건에서는 파라미터 하나만 바꾼다.
  BRANCH_VALUE: branches에 op가 "="인 값이 있다(kind가 REJECTED, CONDITIONAL이면 제외). value에 그 값을 쓴다.
  REQUIRED: params에 required가 true다.
  OVER_LENGTH: params에 maxLength가 있다.
  ABOVE_MAX: params에 maximum이 있다.
  BELOW_MIN, MIN_EDGE: params에 minimum이 있다.
  FORMAT: params에 pattern이 있다.
- param에는 params의 id(P로 시작)를 쓴다. branches의 param은 경로이므로 params에서 path가 같은 항목의 id로 바꾼다.
- BRANCH_VALUE가 아니면 value는 빈 문자열로 둔다. 실제 입력값은 프로그램이 만든다.
- 사실에 해당 속성이 없거나 같은 조건의 후보가 있으면 추가하지 않는다. 추가할 것이 없으면 빈 배열로 둔다. 출력 형식에 added가 없으면 쓰지 않는다.

[scenarioDesc] 이 시나리오의 요구사항을 한두 문장으로 쓴다.

<facts>
{{grounding}}
</facts>
