-- URL strings of a frontend RUN's sources that are not screen calls (download links, window.open, helpers returning a
-- URL): the screen link judgement uses them so that an endpoint some source still builds is never guessed unused.
CREATE TABLE TB_FE_URL_REF (
    RUN_ID      NUMBER(19)          NOT NULL,
    URL_NORM    VARCHAR2(1000 CHAR) NOT NULL,
    FILE_PATH   VARCHAR2(1000 CHAR),
    LINE_NO     NUMBER(10)
);
CREATE INDEX IX_FE_URL_REF_RUN ON TB_FE_URL_REF (RUN_ID);
COMMENT ON TABLE TB_FE_URL_REF IS '화면 소스의 주소 문자열 (호출이 아닌 링크·내려받기·주소 생성 함수 등). 미사용 추정 판정용';
COMMENT ON COLUMN TB_FE_URL_REF.URL_NORM IS '정규화한 주소 ({*} = 소스만으로 알 수 없는 부분)';

-- Why an UNLINKED endpoint is still taken as used: an ambiguous screen call, a call with an unknown part, or a URL
-- string in the sources. Empty for the other statuses and for an unused guess (UNUSED_HINT).
ALTER TABLE TB_FE_ENDPOINT_LINK ADD (USAGE_NOTE VARCHAR2(500 CHAR));
COMMENT ON COLUMN TB_FE_ENDPOINT_LINK.USAGE_NOTE IS 'UNLINKED이지만 사용으로 보는 근거 (모호한 화면 호출 후보 / 주소 일부를 알 수 없는 호출 / 소스의 주소 문자열)';
