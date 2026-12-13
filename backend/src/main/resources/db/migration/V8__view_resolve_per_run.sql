-- View resolves are kept per RUN: a BACKEND RUN stores the Controller return analysis and every FRONTEND
-- RUN linked to it stores its own copy with TARGET_SCREEN_ID of its screens, so the same METHOD_ID
-- appears once per RUN.
ALTER TABLE TB_FE_VIEW_RESOLVE DROP CONSTRAINT PK_FE_VIEW_RESOLVE DROP INDEX;
ALTER TABLE TB_FE_VIEW_RESOLVE ADD CONSTRAINT PK_FE_VIEW_RESOLVE PRIMARY KEY (RUN_ID, METHOD_ID, VIEW_SEQ);
