-- Screen link SERVER_ONLY: no screen source mentions the endpoint, but the server calls it (a URL in the Spring
-- configuration such as Spring Security defaultTargetUrl, or a Java redirect/forward). Before, these were UNLINKED.
ALTER TABLE TB_FE_ENDPOINT_LINK DROP CONSTRAINT CK_FE_EP_LINK_STATUS;
ALTER TABLE TB_FE_ENDPOINT_LINK ADD CONSTRAINT CK_FE_EP_LINK_STATUS
    CHECK (LINK_STATUS IN ('LINKED', 'DEFINED_ONLY', 'SERVER_ONLY', 'UNLINKED'));
COMMENT ON COLUMN TB_FE_ENDPOINT_LINK.LINK_STATUS IS 'LINKED 화면 버튼·이벤트·메뉴에서 호출 / DEFINED_ONLY 호출되지 않는 JS 함수 안에만 있음 / SERVER_ONLY 화면 소스에는 없고 서버 설정·리다이렉트에서 호출 / UNLINKED 화면 소스에 없음';
