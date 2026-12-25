# 테스트 대상 DB(기본: LCS 스키마)의 빈 테이블에 테스트 데이터를 만든다 (Windows PowerShell 5.1 / PowerShell 7).
#
#   .\scripts\create_test_data.ps1                      # 빈 테이블마다 5건
#   .\scripts\create_test_data.ps1 -Rows 10             # 10건
#   .\scripts\create_test_data.ps1 -Tables TB_CPIA_*    # 이름 패턴(쉼표로 여러 개)
#   .\scripts\create_test_data.ps1 -DryRun              # 넣지 않고 대상 테이블과 컬럼 값 출처만 출력
#   .\scripts\create_test_data.ps1 -Clear logs\test-data-20261222-120000.txt   # 그 로그에 기록된 테이블을 다시 비움(-AsUser 로그는 넣은 행만 지움)
#   .\scripts\create_test_data.ps1 -AsUser ygladmin   # 이 스크립트가 채웠던 테이블마다 그 사용자의 데이터 1건 추가
#
# 규칙
#   - 지금 비어 있는 테이블만 채운다. 다시 실행하면 그사이 채워진 테이블은 건너뛴다(기존 데이터는 건드리지 않음).
#   - 다른 테이블에 같은 이름의 컬럼(계획 ID, 부서 ID, 사용자 ID, 코드 등)이 있으면 그 테이블의 실제 값을 쓴다:
#     그 컬럼이 PK인 테이블, 이름이 가장 길게 겹치는 테이블(TB_CPIA_PLAN_DEPT.PLAN_ID → TB_CPIA_PLAN) 순으로 고른다.
#     같은 이름이 없으면 앞 단어를 떼고 찾는다(TRGET_DEPT_ID → DEPT_ID). 화면에서 조인되는 데이터가 되게 하기 위함.
#   - 그 밖의 값은 형식과 이름 규칙으로 만든다: _AT/_YN → Y/N, _DE/_DT(문자) → 날짜 문자열, _ID/_NO/_SN → T+날짜+순번,
#     _CD/_SE/_TY → 01.., DATE → 최근 날짜, NUMBER → 순번, 나머지 문자 → '테스트 <컬럼 설명> n'.
#   - 상위 테이블이 먼저 채워지도록 이름이 짧은(단어가 적은) 테이블부터 넣고, 방금 채운 테이블도 값 출처로 쓴다.
#   - PK 컬럼은 실제 값을 한 번씩만 쓰고 모자라면 생성 값으로 채운다. 그래도 PK가 겹치는 행은 건너뛰고, 넣을 수 없는 테이블은 오류 메시지와 함께 FAILED로 보고한다.
#   - -AsUser: logs\test-data-*.txt 에 FILLED로 남은 테이블(-Tables 를 주면 그 패턴과 겹치는 것만)에 1건씩 넣는다.
#     사용자 컬럼(USER_ID, *_USER_ID, *_USER_CD, *_EMPNO, CHARGER_ID, RGS/UPD_USER_ID)은 그 사용자 ID, *USER_NM 은 이름,
#     DEPT_ID/*_DEPT_ID·OFCPS_ID·CLSF_ID·RSP_ID 는 그 사용자(TB_COSY_PSN_USER)의 값. 날짜는 최근, 생성 ID는 U로 시작한다.
#     앞서 -AsUser 로 같은 사용자 행을 넣은 테이블(로그의 ADDED)은 건너뛰므로 다시 실행해도 늘어나지 않는다.
#
# 접속: Oracle 컨테이너(.env ORACLE_CONTAINER, 기본 oracle-free)의 sqlplus. 비밀번호는 -Password, 환경변수
# TARGET_DB_PASSWORD, TestManager 설정(TB_APP_SETTING의 대상 DB 비밀번호) 순으로 찾는다.
param(
    [int]$Rows = 5,
    [string]$Tables = '',
    [switch]$DryRun,
    [string]$Clear = '',
    [switch]$Force,
    [string]$User = 'LCS',
    [string]$Password = '',
    [string]$Pdb = 'FREEPDB1',
    [string]$Container = '',
    [string]$AsUser = ''
)

. (Join-Path $PSScriptRoot 'tm-common.ps1')
[Console]::OutputEncoding = New-Object Text.UTF8Encoding($false) # sqlplus 출력(한글)을 UTF-8로 읽는다

if (-not $Container) { $Container = Get-Setting 'ORACLE_CONTAINER' 'oracle-free' }
if ($Rows -lt 1 -or $Rows -gt 1000) { throw "-Rows 는 1~1000 이어야 합니다" }
if ($AsUser -and $AsUser -notmatch '^[A-Za-z0-9_.@-]{1,100}$') { throw "잘못된 사용자 ID: $AsUser" }
if ($User -notmatch '^[A-Za-z][A-Za-z0-9_$#]{0,127}$') { throw "잘못된 스키마 이름: $User" }

function Invoke-SqlPlus([string]$connect, [string]$body) {
    # body를 컨테이너 안 임시 파일로 실행한다(비밀번호가 명령줄에 드러나지 않게 접속문도 파일에 둔다).
    $name = 'tm-testdata-' + [guid]::NewGuid().ToString('N') + '.sql'
    $local = Join-Path ([IO.Path]::GetTempPath()) $name
    $text = "whenever sqlerror exit 1`nset pagesize 0 linesize 4000 trimspool on feedback off heading off verify off serveroutput on size unlimited`n" +
            "connect $connect`n$body`nexit`n"
    [IO.File]::WriteAllText($local, $text, (New-Object Text.UTF8Encoding($false)))
    try {
        docker cp $local "${Container}:/tmp/$name" | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "docker cp 실패 (컨테이너 $Container 실행 중인지 확인)" }
        $out = docker exec -e NLS_LANG=KOREAN_KOREA.AL32UTF8 $Container sqlplus -s /nolog "@/tmp/$name"
        $rc = $LASTEXITCODE
        docker exec -u 0 $Container rm -f "/tmp/$name" | Out-Null # docker cp 파일은 root 소유
        if ($rc -ne 0) { throw "sqlplus 실패 (종료 코드 $rc):`n$($out -join "`n")" }
        return $out
    } finally {
        Remove-Item $local -ErrorAction SilentlyContinue
    }
}

function Get-TargetPassword {
    if ($Password) { return $Password }
    $fromEnv = Get-Setting 'TARGET_DB_PASSWORD' ''
    if ($fromEnv) { return $fromEnv }
    $appUser = Get-Setting 'APP_USER' 'TESTMGR'
    $appPw = Get-Setting 'APP_USER_PASSWORD' ''
    if (-not $appPw) { throw "-Password 를 주거나 TARGET_DB_PASSWORD 를 설정하세요" }
    $out = Invoke-SqlPlus "$appUser/`"$appPw`"@$Pdb" "select SETTING_VALUE from TB_APP_SETTING where SETTING_KEY = 'analyzer.testgen.target-db.password';"
    $v = ($out | Where-Object { $_.Trim() -ne '' } | Select-Object -First 1)
    if (-not $v) { throw "TestManager 설정에 대상 DB 비밀번호가 없습니다. -Password 를 주세요" }
    return $v.Trim()
}

$pw = Get-TargetPassword
$connect = "$User/`"$pw`"@$Pdb"
$logDir = Join-Path $Root 'logs'
New-Item -ItemType Directory -Force $logDir | Out-Null

# ------------------------------------------------------------------ -Clear: 로그에 기록된(이 스크립트가 채운) 테이블을 다시 비운다
if ($Clear) {
    if (-not (Test-Path $Clear)) { throw "로그 파일 없음: $Clear" }
    $added = @(Get-Content $Clear -Encoding UTF8 | Where-Object { $_ -match '^ADDED\s+([A-Za-z][A-Za-z0-9_$#]*)\s+([A-Za-z0-9+/]{18})$' } |
               ForEach-Object { ,@($Matches[1], $Matches[2]) })
    if ($added.Count) {
        Write-Host ("-AsUser 로 넣은 {0}건을 지웁니다 (테이블의 다른 행은 그대로)." -f $added.Count)
        if (-not $Force) {
            $ans = Read-Host '계속할까요? (y/N)'
            if ($ans -ne 'y') { Write-Host '취소했습니다.'; return }
        }
        $sql = ($added | ForEach-Object { "delete from ""$($_[0])"" where rowid = chartorowid('$($_[1])');" }) -join "`n"
        Invoke-SqlPlus $connect "$sql`ncommit;" | Out-Null
        Write-Host '지웠습니다.'
        return
    }
    $names = Get-Content $Clear -Encoding UTF8 | Where-Object { $_ -match '^FILLED\s+(\S+)' } | ForEach-Object { ($_ -split '\s+')[1] }
    $names = $names | Where-Object { $_ -match '^[A-Za-z][A-Za-z0-9_$#]*$' } | Select-Object -Unique
    if (-not $names) { Write-Host '로그에 채운 테이블(FILLED)이 없습니다.'; return }
    Write-Host ("다음 {0}개 테이블의 모든 행을 지웁니다 (스크립트 실행 전에는 비어 있던 테이블):" -f $names.Count)
    $names | ForEach-Object { Write-Host "  $_" }
    if (-not $Force) {
        $ans = Read-Host '그 뒤에 직접 넣은 데이터도 함께 지워집니다. 계속할까요? (y/N)'
        if ($ans -ne 'y') { Write-Host '취소했습니다.'; return }
    }
    $sql = ($names | ForEach-Object { "delete from ""$_"";" }) -join "`n"
    Invoke-SqlPlus $connect "$sql`ncommit;" | Out-Null
    Write-Host '비웠습니다.'
    return
}

# ------------------------------------------------------------------ 생성
$patterns = @($Tables -split ',' | ForEach-Object { $_.Trim().ToUpper() } | Where-Object { $_ })
foreach ($p in $patterns) { if ($p -notmatch '^[A-Z0-9_$#*%]+$') { throw "잘못된 테이블 패턴: $p" } }
$filter = if ($patterns.Count) {
    '(' + (($patterns | ForEach-Object { "table_name like '" + $_.Replace('*', '%') + "'" }) -join ' or ') + ')'
} else { '1 = 1' }
if ($AsUser) {
    # 이 스크립트가 채웠던 테이블(로그의 FILLED)만 대상
    $prev = Get-ChildItem $logDir -Filter 'test-data-*.txt' | ForEach-Object { Get-Content $_.FullName -Encoding UTF8 } |
            Where-Object { $_ -match '^FILLED\s+([A-Za-z][A-Za-z0-9_$#]*)\s' } | ForEach-Object { $Matches[1].ToUpper() } | Select-Object -Unique
    if (-not $prev) { throw "logs\test-data-*.txt 에 채운 테이블(FILLED) 기록이 없습니다" }
    # 앞서 같은 사용자로 넣은(-AsUser 로그의 ADDED) 테이블은 건너뛴다: 다시 실행해도 늘어나지 않게
    $done = Get-ChildItem $logDir -Filter 'test-data-*.txt' | Where-Object {
                (Get-Content $_.FullName -Encoding UTF8 -TotalCount 1) -match " asUser=$([regex]::Escape($AsUser)) " } |
            ForEach-Object { Get-Content $_.FullName -Encoding UTF8 } |
            Where-Object { $_ -match '^ADDED\s+(\S+)\s' } | ForEach-Object { $Matches[1].ToUpper() } | Select-Object -Unique
    $todo = @($prev | Where-Object { $done -notcontains $_ })
    if ($done) { Write-Host ("이미 {0} 행을 넣은 테이블 {1}개는 건너뜁니다 (지우려면 그 로그로 -Clear)." -f $AsUser, @($done).Count) }
    if (-not $todo.Count) { Write-Host "추가할 테이블이 없습니다."; return }
    $filter = "($filter) and table_name in (" + (($todo | ForEach-Object { "'$_'" }) -join ',') + ')'
}

$plsql = @'
declare
  g_rows constant pls_integer := __ROWS__;
  g_dry  constant boolean := __DRY__;
  g_user constant varchar2(100) := '__ASUSER__';   -- -AsUser: one row per table owned by this user
  g_tag  constant varchar2(1) := case when g_user is null then 'T' else 'U' end;
  u_nm   varchar2(4000);
  u_dept varchar2(4000);
  u_ofc  varchar2(4000);
  u_clsf varchar2(4000);
  u_rsp  varchar2(4000);
  type t_flag  is table of boolean index by varchar2(128);
  type t_list  is table of varchar2(4000) index by pls_integer;
  type t_cache is table of t_list index by varchar2(300);
  type t_src   is table of varchar2(300) index by varchar2(300);
  nonempty t_flag;
  cache    t_cache;
  srcof    t_src;

  function lit(v varchar2) return varchar2 is
  begin
    return case when v is null then 'NULL' else '''' || replace(v, '''', '''''') || '''' end;
  end;

  function has_rows(t varchar2) return boolean is
    n number;
  begin
    if not nonempty.exists(t) then
      execute immediate 'select count(*) from "' || t || '" where rownum <= 1' into n;
      nonempty(t) := n > 0;
    end if;
    return nonempty(t);
  end;

  function prefix_len(a varchar2, b varchar2) return pls_integer is
    i pls_integer := 0;
  begin
    while i < least(length(a), length(b)) and substr(a, i + 1, 1) = substr(b, i + 1, 1) loop
      i := i + 1;
    end loop;
    return i;
  end;

  -- real values of a column name in another table that has rows: the table where it is (part of) the PK first, then the
  -- table whose name shares the longest prefix with this one; a shorter name (TRGET_DEPT_ID -> DEPT_ID) when none
  function samples(p_tab varchar2, p_col varchar2, p_num boolean, p_own boolean) return t_list is
    l     t_list;
    key   varchar2(300) := p_tab || '|' || p_col;
    name  varchar2(128) := p_col;
    best  varchar2(128);
    score number;
    top   number;
  begin
    if cache.exists(key) then
      return cache(key);
    end if;
    loop
      best := null;
      top := -1;
      for c in (select c.table_name, c.data_type,
                       (select count(*) from user_cons_columns cc
                          join user_constraints k on k.constraint_name = cc.constraint_name and k.constraint_type = 'P'
                         where cc.table_name = c.table_name and cc.column_name = c.column_name) pk,
                       (select count(*) from user_cons_columns cc
                          join user_constraints k on k.constraint_name = cc.constraint_name and k.constraint_type = 'P'
                         where cc.table_name = c.table_name) pkcols
                  from user_tab_columns c
                  join user_tables t on t.table_name = c.table_name
                 where c.column_name = name and c.table_name <> p_tab
                   and c.data_type in ('VARCHAR2', 'CHAR', 'NUMBER')) loop
        -- the table's own ID (its only PK column) comes only from tables of the same module (TB_CPIA_...)
        if (c.data_type = 'NUMBER') = p_num
           and (not p_own or regexp_substr(c.table_name, '^[^_]+_[^_]+') = regexp_substr(p_tab, '^[^_]+_[^_]+'))
           and has_rows(c.table_name) then
          -- master table (the column is its whole PK) > parent by name (TB_CPIA_PLAN for TB_CPIA_PLAN_DEPT) > PK > prefix
          score := case when c.pk = 1 and c.pkcols = 1 then 4000 else 0 end
                   + case when p_tab like c.table_name || '\_%' escape '\' then 2000 else 0 end
                   + c.pk * 1000 + prefix_len(p_tab, c.table_name);
          if score > top then
            top := score;
            best := c.table_name;
          end if;
        end if;
      end loop;
      exit when best is not null or instr(name, '_') = 0 or instr(name, '_', 1, 2) = 0;
      name := substr(name, instr(name, '_') + 1);
    end loop;
    if best is not null then
      execute immediate 'select v from (select distinct to_char("' || name || '") v from "' || best || '" where "' || name
                        || '" is not null order by 1 desc) where rownum <= 50' bulk collect into l;
      srcof(key) := best || '.' || name;
    end if;
    cache(key) := l;
    return l;
  end;

  -- a generated value (SQL expression) for row i
  function gen(p_col varchar2, p_type varchar2, p_len number, p_prec number, p_scale number, p_cmt varchar2, i pls_integer)
    return varchar2 is
    v   varchar2(4000);
    lim number;
  begin
    if p_type = 'DATE' or p_type like 'TIMESTAMP%' then
      return 'SYSDATE - ' || (i * 3);
    elsif p_type = 'CLOB' then
      return lit('테스트 ' || nvl(p_cmt, p_col) || ' 내용 ' || i);
    elsif p_type in ('BLOB', 'RAW', 'LONG RAW', 'BFILE') then
      return 'NULL';
    elsif p_type = 'NUMBER' then
      lim := case when p_prec is null then null else power(10, p_prec - nvl(p_scale, 0)) - 1 end;
      v := case
             when regexp_like(p_col, '(_YEAR|_YY|_YR)$') then to_char(sysdate, 'YYYY')
             when regexp_like(p_col, '(_AMT|_AMOUNT|_PRICE)$') then to_char(i * 10000)
             else to_char(i)
           end;
      return to_char(case when lim is null then to_number(v) else least(to_number(v), lim) end);
    end if;
    v := case
           when p_len = 1 or regexp_like(p_col, '(_AT|_YN)$') then case when mod(i, 4) = 0 then 'N' else 'Y' end
           when regexp_like(p_col, '(_DE|_DT|_DAY|_DATE|_YMD|_BGNDE|_ENDDE)$') then
             case when p_len >= 14 then to_char(sysdate - i * 7, 'YYYYMMDDHH24MISS')
                  when p_len >= 10 then to_char(sysdate - i * 7, 'YYYY-MM-DD')
                  when p_len >= 8  then to_char(sysdate - i * 7, 'YYYYMMDD')
                  else to_char(sysdate, 'YYYYMM') end
           when regexp_like(p_col, '(_YEAR|_YY|_YR)$') then to_char(sysdate, 'YYYY')
           when regexp_like(p_col, '(_TIME|_HM)$') then to_char(sysdate, 'HH24MI')
           when regexp_like(p_col, '(EMAIL)') then 'test' || i || '@example.com'
           when regexp_like(p_col, '(TELNO|_TEL|MBTLNUM|PHONE|FXNUM)') then '010-0000-' || lpad(i, 4, '0')
           when regexp_like(p_col, '(_ID|_NO|_KEY|_SN|_SEQ)$') then g_tag || to_char(sysdate, 'YYMMDD') || lpad(i, 4, '0')
           when regexp_like(p_col, '(_CD|_CODE|_SE|_TY|_STTUS|_KND|_CL|_GBN|_DIV)$') then lpad(i, 2, '0')
           when regexp_like(p_col, '(_URL|_PATH|_COURS)$') then '/test/' || lower(p_col) || '/' || i
           else '테스트 ' || nvl(p_cmt, p_col) || ' ' || i
         end;
    return lit(substrb(v, 1, p_len));
  end;

  -- -AsUser: the value of a user column (SQL literal), null when the column is not about the user
  function userval(p_col varchar2, p_type varchar2, p_len number) return varchar2 is
    v varchar2(4000);
  begin
    if g_user is null or p_type not in ('VARCHAR2', 'CHAR') then
      return null;
    end if;
    v := case
           when regexp_like(p_col, '(^|_)USER_(ID|CD)$|_EMPNO$|^CHARGER_ID$') then g_user
           when regexp_like(p_col, '(^|_)USER_NM$') then u_nm
           when regexp_like(p_col, '(^|_)DEPT_ID$') then u_dept
           when p_col = 'OFCPS_ID' then u_ofc
           when p_col = 'CLSF_ID' then u_clsf
           when p_col = 'RSP_ID' then u_rsp
         end;
    return case when v is null or lengthb(v) > p_len then null else lit(v) end;
  end;

begin
  if g_user is not null then
    begin
      select user_nm, dept_id, ofcps_id, clsf_id, rsp_id into u_nm, u_dept, u_ofc, u_clsf, u_rsp
        from tb_cosy_psn_user where user_id = g_user;
    exception
      when no_data_found then
        raise_application_error(-20001, 'TB_COSY_PSN_USER 에 없는 사용자: ' || g_user);
    end;
  end if;
  for t in (select table_name from user_tables
             where __FILTER__ and temporary = 'N' and table_name not like 'BIN$%'
             order by length(table_name) - length(replace(table_name, '_')), table_name) loop
    if g_user is null and has_rows(t.table_name) then
      continue;
    end if;
    declare
      cols  varchar2(32767);
      vals  varchar2(32767);
      ok    pls_integer := 0;
      dup   pls_integer := 0;
      err   varchar2(1000);
      l     t_list;
      is_first boolean := true;
      uv    varchar2(4000);
      rid   varchar2(30);
    begin
      -- -AsUser: up to 60 tries for one row (each try moves the sampled / generated key values on)
      for i in 1 .. case when g_user is null then g_rows else 60 end loop
        cols := null;
        vals := null;
        for c in (select c.column_name, c.data_type, c.data_length, c.data_precision, c.data_scale, c.virtual_column,
                         substr(m.comments, 1, 40) cmt,
                         (select case when count(*) = 1 and max(cc.column_name) = c.column_name then 1 else 0 end
                            from user_cons_columns cc
                            join user_constraints k on k.constraint_name = cc.constraint_name and k.constraint_type = 'P'
                           where cc.table_name = c.table_name) own,
                         (select count(*) from user_cons_columns cc
                            join user_constraints k on k.constraint_name = cc.constraint_name and k.constraint_type = 'P'
                           where cc.table_name = c.table_name and cc.column_name = c.column_name) inpk
                    from user_tab_cols c
                    left join user_col_comments m on m.table_name = c.table_name and m.column_name = c.column_name
                   where c.table_name = t.table_name and c.hidden_column = 'NO' and c.virtual_column = 'NO'
                   order by c.column_id) loop
          -- sequence numbers (SORT_SN, LN_SN, SEQ) are the row number, never another table's value
          if c.data_type in ('VARCHAR2', 'CHAR', 'NUMBER')
             and not (c.data_type = 'NUMBER' and regexp_like(c.column_name, '(SN|SEQ|ORDR|_NO|_ORD)$')) then
            l := samples(t.table_name, c.column_name, c.data_type = 'NUMBER', c.own = 1);
          else
            l.delete;
          end if;
          uv := userval(c.column_name, c.data_type, c.data_length);
          cols := cols || case when cols is null then '' else ', ' end || '"' || c.column_name || '"';
          vals := vals || case when vals is null then '' else ', ' end
                  || case when uv is not null then uv
                          -- a PK column takes each real value once, then generated ones: repeating a value would only repeat the key
                          else case when l.count > 0 and (c.inpk = 0 or i <= l.count) then
                            case when c.data_type = 'NUMBER' then l(mod(i - 1, l.count) + 1)
                                 else lit(substrb(l(mod(i - 1, l.count) + 1), 1, c.data_length)) end
                          else gen(c.column_name, c.data_type, c.data_length, c.data_precision, c.data_scale, c.cmt, i) end end;
          if g_dry and is_first then
            dbms_output.put_line('MAP ' || t.table_name || '.' || c.column_name || ' <- '
                                 || case when uv is not null then uv
                                         when srcof.exists(t.table_name || '|' || c.column_name)
                                         then srcof(t.table_name || '|' || c.column_name) else '(생성)' end);
          end if;
        end loop;
        is_first := false;
        exit when g_dry;
        begin
          execute immediate 'insert into "' || t.table_name || '" (' || cols || ') values (' || vals || ') returning rowidtochar(rowid) into :r'
            returning into rid;
          ok := ok + 1;
          if g_user is not null then
            commit;
            dbms_output.put_line('ADDED ' || t.table_name || ' ' || rid);
            exit;
          end if;
        exception
          when dup_val_on_index then
            dup := dup + 1;
          when others then
            err := substr(sqlerrm, 1, 300);
            exit;
        end;
      end loop;
      if g_dry then
        dbms_output.put_line('EMPTY ' || t.table_name);
      elsif g_user is not null then
        if ok = 0 then
          rollback;
          dbms_output.put_line('FAILED ' || t.table_name || ' ' || nvl(err, 'PK 중복으로 넣은 행 없음'));
        end if;
      elsif ok > 0 then
        commit;
        nonempty(t.table_name) := true; -- a source for the tables after it
        dbms_output.put_line('FILLED ' || t.table_name || ' ' || ok || case when dup > 0 then ' (PK 중복 ' || dup || '건 건너뜀)' else '' end
                             || case when err is not null then ' · 중단: ' || err else '' end);
      else
        rollback;
        dbms_output.put_line('FAILED ' || t.table_name || ' ' || nvl(err, 'PK 중복으로 넣은 행 없음'));
      end if;
    end;
  end loop;
end;
/
'@
$plsql = $plsql.Replace('__ROWS__', [string]$Rows).Replace('__DRY__', $(if ($DryRun) { 'true' } else { 'false' })).Replace('__FILTER__', $filter).Replace('__ASUSER__', $AsUser)

Write-Host ("대상: {0}@{1} (컨테이너 {2}) · 테이블당 {3}건{4}" -f $User, $Pdb, $Container, $(if ($AsUser) { "1($AsUser)" } else { $Rows }), $(if ($DryRun) { ' · DRY RUN' } else { '' }))
$out = Invoke-SqlPlus $connect $plsql
$lines = @($out | Where-Object { $_ -match '^(FILLED|ADDED|SKIP|FAILED|EMPTY|MAP) ' })

if ($DryRun) {
    $lines | ForEach-Object { Write-Host $_ }
    Write-Host ("빈 테이블 {0}개 (넣지 않음)" -f @($lines | Where-Object { $_ -like 'EMPTY *' }).Count)
    return
}
$filled = @($lines | Where-Object { $_ -like 'FILLED *' -or $_ -like 'ADDED *' })
$lines | Where-Object { $_ -like 'SKIP *' } | ForEach-Object { Write-Host $_ -ForegroundColor DarkGray }
$failed = @($lines | Where-Object { $_ -like 'FAILED *' })
$filled | ForEach-Object { Write-Host $_ }
$failed | ForEach-Object { Write-Host $_ -ForegroundColor Yellow }
if ($filled.Count -or $failed.Count) {
    $log = Join-Path $logDir ('test-data-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.txt')
    $head = "# create_test_data.ps1 $User@$Pdb rows=$Rows tables=$Tables asUser=$AsUser $(Get-Date -Format s)"
    [IO.File]::WriteAllLines($log, [string[]](@($head) + $lines), (New-Object Text.UTF8Encoding($false)))
    Write-Host ("채움 {0}개 · 실패 {1}개 · 로그 {2} (되돌리기: -Clear {2})" -f $filled.Count, $failed.Count, $log)
} else {
    Write-Host $(if ($AsUser) { "추가할 테이블이 없습니다 (모두 $AsUser 행이 있음)." } else { '비어 있는 대상 테이블이 없습니다.' })
}
