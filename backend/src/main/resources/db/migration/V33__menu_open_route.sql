-- React 메뉴: 앱이 옛 메뉴 주소(.do)를 바꿔 여는 화면 경로 (legacyPaths 표). 화면 열기 버튼이 이 경로를 연다.
ALTER TABLE TB_FE_MENU ADD (OPEN_ROUTE VARCHAR2(1000 CHAR));
COMMENT ON COLUMN TB_FE_MENU.OPEN_ROUTE IS '화면 경로 (React 앱이 옛 메뉴 주소를 바꿔 여는 경로, legacyPaths)';
