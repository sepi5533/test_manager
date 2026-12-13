다음은 확정된 업무 흐름 1개의 사실과 규칙으로 만든 TC 후보(candidates)다. 후보를 다듬어 이 시나리오의 TC 목록을 만들어라.
- 후보를 채택·수정하면 candidate에 후보 id를 쓰고, 새 TC면 null로 한다. 새 TC도 evidence가 있어야 한다.
- NORMAL은 반드시 1건 이상 둔다. TC는 최대 maxCases건이다.
- type은 NORMAL, ALTERNATE, EXCEPTION, BOUNDARY 중 하나, expected는 REFLECTED(정상 반영), NOT_REFLECTED(미반영), ERROR_LOGGED(오류 이력 반영) 중 하나다.
- targetSteps는 steps의 S id, branch.param은 params의 P id여야 한다.
- name은 업무 용어로 60자 이내, purpose는 무엇을 확인하는지, verifyMethod는 판정 기준과 확인 방법을 쓴다.
- scenarioDesc에는 이 시나리오의 요구사항을 한두 문장으로 쓴다.

<facts>
{{grounding}}
</facts>
