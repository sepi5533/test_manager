-- Settings changed on the Test Manager home screen (test-generation AI, target DB). A row overrides the
-- application.yml / .env value of the same key from the next start and immediately on save.
CREATE TABLE TB_APP_SETTING (
    SETTING_KEY     VARCHAR2(100)   NOT NULL,
    SETTING_VALUE   VARCHAR2(4000),
    SECRET_YN       CHAR(1)         DEFAULT 'N' NOT NULL,
    UPDATED_BY      VARCHAR2(100),
    UPDATED_AT      TIMESTAMP       DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT PK_APP_SETTING PRIMARY KEY (SETTING_KEY),
    CONSTRAINT CK_APP_SETTING_SECRET CHECK (SECRET_YN IN ('Y', 'N'))
);

COMMENT ON TABLE TB_APP_SETTING IS '화면에서 바꾼 실행 설정 (application.yml·.env 값보다 우선)';
COMMENT ON COLUMN TB_APP_SETTING.SETTING_KEY IS '설정 키 (analyzer.* 속성 이름)';
COMMENT ON COLUMN TB_APP_SETTING.SETTING_VALUE IS '설정 값 (비밀값은 화면에 돌려주지 않음)';
COMMENT ON COLUMN TB_APP_SETTING.SECRET_YN IS '비밀값 여부 (API 키·비밀번호)';
COMMENT ON COLUMN TB_APP_SETTING.UPDATED_BY IS '마지막 수정자 (X-User)';
COMMENT ON COLUMN TB_APP_SETTING.UPDATED_AT IS '마지막 수정 시각';
