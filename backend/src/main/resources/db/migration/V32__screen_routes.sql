-- React 화면 하나가 여러 경로를 담당하는 경우 (<AdminPage area="menus"/> 를 /admin/menus, /admin/codes ... 에 등록):
-- ROUTE_PATH 는 첫 경로, ROUTE_PATHS 는 전체 경로. 메뉴 진입 URL 은 이 중 가장 구체적으로 맞는 경로의 화면에 연결

ALTER TABLE TB_FE_SCREEN ADD (ROUTE_PATHS VARCHAR2(4000 CHAR));

COMMENT ON COLUMN TB_FE_SCREEN.ROUTE_PATHS IS '화면의 전체 라우트 경로 (JSON 배열, 2개 이상일 때만). ROUTE_PATH 는 그 첫 번째';
