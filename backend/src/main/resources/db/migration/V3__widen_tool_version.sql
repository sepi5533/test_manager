-- TOOL_VERSION now records application, JavaParser and JGit versions (design 1.3: tool version per RUN).
ALTER TABLE TB_ANALYSIS_RUN MODIFY (TOOL_VERSION VARCHAR2(200));
