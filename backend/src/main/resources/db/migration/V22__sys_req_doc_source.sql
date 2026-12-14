-- Requirement definition documents per system, kept apart for the backend (program documents) and the frontend
-- (screen documents): the list file, the folder holding the documents and the file name pattern. Loading a scope
-- replaces only that scope's rows in TB_TEST_REQUIREMENT (one requirement per document).

CREATE TABLE TB_SYS_REQ_SRC (
    SYSTEM_CODE         VARCHAR2(50 CHAR)   NOT NULL,
    REQ_SCOPE           VARCHAR2(10)        NOT NULL,
    LIST_FILE_PATH      VARCHAR2(1000 CHAR),
    FOLDER_PATH         VARCHAR2(1000 CHAR),
    FILE_PATTERN        VARCHAR2(500 CHAR),
    USE_YN              CHAR(1)             DEFAULT 'Y' NOT NULL,
    LAST_LOADED_AT      TIMESTAMP,
    LAST_LOADED_BY      VARCHAR2(100 CHAR),
    LAST_LOADED_DOCS    NUMBER(9),
    LAST_LOADED_ITEMS   NUMBER(9),
    REG_ID              VARCHAR2(100 CHAR)  NOT NULL,
    REG_DT              TIMESTAMP           DEFAULT SYSTIMESTAMP NOT NULL,
    MOD_ID              VARCHAR2(100 CHAR),
    MOD_DT              TIMESTAMP,
    CONSTRAINT PK_SYS_REQ_SRC PRIMARY KEY (SYSTEM_CODE, REQ_SCOPE),
    CONSTRAINT FK_SYS_REQ_SRC_SYSTEM FOREIGN KEY (SYSTEM_CODE) REFERENCES TB_SYS_SYSTEM (SYSTEM_CODE) ON DELETE CASCADE,
    CONSTRAINT CK_SYS_REQ_SRC_SCOPE CHECK (REQ_SCOPE IN ('BACKEND', 'FRONTEND')),
    CONSTRAINT CK_SYS_REQ_SRC_USE CHECK (USE_YN IN ('Y', 'N'))
);
COMMENT ON TABLE TB_SYS_REQ_SRC IS '요구사항 정의서 위치: 백엔드(프로그램)·프론트엔드(화면) 구분별 목록 파일·폴더·파일 패턴';
COMMENT ON COLUMN TB_SYS_REQ_SRC.LIST_FILE_PATH IS '요구사항 정의서 목록 파일 (PDF·MD·TXT 등, 보기용)';
COMMENT ON COLUMN TB_SYS_REQ_SRC.FOLDER_PATH IS '요구사항 정의서가 있는 폴더 (하위 폴더 포함)';
COMMENT ON COLUMN TB_SYS_REQ_SRC.FILE_PATTERN IS '정의서 파일 이름 패턴 (* ? 와일드카드, | 로 여러 개)';
COMMENT ON COLUMN TB_SYS_REQ_SRC.LAST_LOADED_ITEMS IS '마지막 적재의 세부 요구사항(REQ- 행) 합계';

ALTER TABLE TB_TEST_REQUIREMENT ADD (
    REQ_SCOPE           VARCHAR2(10),
    DETAIL_CNT          NUMBER(6)
);
COMMENT ON COLUMN TB_TEST_REQUIREMENT.REQ_SCOPE IS 'BACKEND / FRONTEND = 정의서 폴더에서 적재 (구분별 교체), NULL = CSV 등록';
COMMENT ON COLUMN TB_TEST_REQUIREMENT.DETAIL_CNT IS '정의서 안의 세부 요구사항(REQ- 행) 수';
