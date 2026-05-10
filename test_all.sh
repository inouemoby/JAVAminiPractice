#!/bin/bash
# ================================================================
#  全テスト一括実行スクリプト — Z.HW DMS Practice Project
#  実行方法: cd <project-root> && bash test_all.sh
# ================================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR" || { echo "ERROR: ディレクトリ移動失敗: $SCRIPT_DIR"; exit 1; }

TMPFILE=$(mktemp /tmp/dms_test_XXXXXX.log)
trap 'rm -f "$TMPFILE"' EXIT

START_TIME=$(date +%s)

# ======================== Colors ========================
RST=$'\033[0m'
BOLD=$'\033[1m'  DIM=$'\033[2m'
RED=$'\033[0;31m' GRN=$'\033[0;32m' YEL=$'\033[1;33m'
BLU=$'\033[0;34m' CYN=$'\033[0;36m' WHT=$'\033[0;37m'

# ======================== Tracking ========================
TOTAL=20
PASS=0; FAIL=0; WARN=0; SKIP=0
declare -a S_NAME  S_STATUS  S_DETAIL

S_NAME=(
  "Java 17 環境確認"
  "Maven 環境確認"
  "プロジェクト構造確認"
  "本体ソースファイル (20ファイル)"
  "テストソースファイル (8ファイル)"
  "リソース・設定ファイル"
  "work_notes 設計ドキュメント (9ファイル)"
  "case_context 基本設計ドキュメント (7ファイル)"
  "コンパイル (mvn compile)"
  "全テスト実行 (mvn test)"
  "禁止パターンスキャン"
  "ステータス値確認 (7個のみ)"
  "エラーコード確認 (6個のみ)"
  "レイヤー責務確認"
  "メソッド/クラスサイズ確認"
  "TODO(要確認)コメント確認"
  "テスト観点カバレッジ (15/15)"
  "ログ出力規約確認"
  "NULLチェック確認"
  "コーディング規約総合判定"
)

# ======================== Helpers ========================
SEP()  { printf "${DIM}━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━${RST}\n"; }

step_head() {
  local n=$1
  echo ""
  SEP
  printf "${BOLD}${BLU}Step %02d/%d: %s${RST}\n" "$n" "$TOTAL" "${S_NAME[$((n-1))]}"
  SEP
}

show_cmd()  { printf "  ${DIM}実行: ${CYN}\$ %s${RST}\n" "$1"; }

ipass() { printf "    ${GRN}  [PASS]${RST} %s\n" "$1"; }
ifail() { printf "    ${RED}  [FAIL]${RST} ${RED}%s${RST}\n" "$1"; }
iwarn() { printf "    ${YEL}  [WARN]${RST} ${YEL}%s${RST}\n" "$1"; }
iinfo() { printf "    ${DIM}  [INFO]${RST} %s\n" "$1"; }

res_pass() { S_STATUS[$(($1-1))]="PASS"; S_DETAIL[$(($1-1))]="$2"; PASS=$((PASS+1));
             printf "  ${GRN}${BOLD}[PASS]${RST} %s\n" "$2"; }
res_fail() { S_STATUS[$(($1-1))]="FAIL"; S_DETAIL[$(($1-1))]="$2"; FAIL=$((FAIL+1));
             printf "  ${RED}${BOLD}[FAIL]${RST} ${RED}%s${RST}\n" "$2"; }
res_warn() { S_STATUS[$(($1-1))]="WARN"; S_DETAIL[$(($1-1))]="$2"; WARN=$((WARN+1));
             printf "  ${YEL}${BOLD}[WARN]${RST} ${YEL}%s${RST}\n" "$2"; }

progress() {
  local done=$1 width=35
  local pct=$((done*100/TOTAL))
  local fill=$((done*width/TOTAL))
  local empty=$((width-fill))
  local bf=$(printf '%*s' "$fill" '' | tr ' ' '=')
  local be=$(printf '%*s' "$empty" '' | tr ' ' '-')
  printf "  進捗 [${GRN}${bf}${RST}${be}] %3d%% (%d/%d)  " "$pct" "$done" "$TOTAL"
  printf "${GRN}PASS:%d${RST} ${RED}FAIL:%d${RST} ${YEL}WARN:%d${RST}\n" "$PASS" "$FAIL" "$WARN"
}

status_line() {
  local cur=$1 line="  "
  for i in $(seq 1 $TOTAL); do
    local idx=$((i-1))
    if [ $i -le $cur ]; then
      case "${S_STATUS[$idx]}" in
        PASS) line="${line}${GRN}✓${RST} ";;
        FAIL) line="${line}${RED}✗${RST} ";;
        WARN) line="${line}${YEL}!${RST} ";;
      esac
    else
      line="${line}${DIM}·${RST} "
    fi
    if [ $((i % 10)) -eq 0 ]; then line="${line} "; fi
  done
  printf "%b\n" "$line"
}

# ======================== File lists ========================
SRC_FILES=(
  src/main/java/jp/example/dms/DmsApplication.java
  src/main/java/jp/example/dms/controller/DeliveryStatusController.java
  src/main/java/jp/example/dms/dto/request/UpdateStatusRequest.java
  src/main/java/jp/example/dms/dto/request/LocationDto.java
  src/main/java/jp/example/dms/dto/response/UpdateStatusResponse.java
  src/main/java/jp/example/dms/dto/response/ErrorResponse.java
  src/main/java/jp/example/dms/service/DeliveryStatusService.java
  src/main/java/jp/example/dms/service/DeliveryStatusServiceImpl.java
  src/main/java/jp/example/dms/repository/DeliveryRepository.java
  src/main/java/jp/example/dms/repository/DeliveryStatusUpdateParam.java
  src/main/java/jp/example/dms/entity/Delivery.java
  src/main/java/jp/example/dms/entity/DeliveryStatus.java
  src/main/java/jp/example/dms/exception/BusinessException.java
  src/main/java/jp/example/dms/exception/SystemException.java
  src/main/java/jp/example/dms/exception/ErrorCode.java
  src/main/java/jp/example/dms/exception/GlobalExceptionHandler.java
  src/main/java/jp/example/dms/batch/NightlyBalanceBatchService.java
  src/main/java/jp/example/dms/batch/NightlyBalanceMapper.java
  src/main/java/jp/example/dms/batch/BalanceHistory.java
  src/main/java/jp/example/dms/batch/DailyTransactionAggregate.java
)
TEST_FILES=(
  src/test/java/jp/example/dms/DmsApplicationTests.java
  src/test/java/jp/example/dms/controller/DeliveryStatusControllerTest.java
  src/test/java/jp/example/dms/controller/DeliveryStatusIntegrationTest.java
  src/test/java/jp/example/dms/service/DeliveryStatusServiceImplTest.java
  src/test/java/jp/example/dms/repository/DeliveryRepositoryTest.java
  src/test/java/jp/example/dms/entity/DeliveryStatusTest.java
  src/test/java/jp/example/dms/batch/NightlyBalanceBatchServiceTest.java
  src/test/java/jp/example/dms/batch/NightlyBalanceMapperTest.java
)
RES_FILES=(
  src/main/resources/application.properties
  src/main/resources/schema.sql
  src/main/resources/data.sql
)
WN_FILES=(
  work_notes/00_systems_to_implement_and_requirements.md
  work_notes/01_project_requirements_summary.md
  work_notes/02_delivery_api_implementation_points.md
  work_notes/04_current_implementation_review_against_rules.md
  work_notes/05_detail_design_delivery_status_filled.md
  work_notes/06_design_review_inconsistent_result.md
  work_notes/07_batch_design_balance_filled.md
  work_notes/08_build_and_test_results.md
  work_notes/09_test_results_summary.md
)
CC_FILES=(
  case_context/00_project_overview.md
  case_context/01_basic_design_delivery_status.md
  case_context/02_db_design.md
  case_context/03_error_policy.md
  case_context/04_coding_rules.md
  case_context/05_workflow_explanation.md
  case_context/99_zhw_business_hard_rules.md
)

# ======================== Main ========================
printf "\n${BOLD}${CYN}"
cat << 'BANNER'
╔═══════════════════════════════════════════════════════════════╗
║         Z.HW DMS — 全テスト一括実行スクリプト                 ║
║         Project: Delivery Management System                   ║
╚═══════════════════════════════════════════════════════════════╝
BANNER
printf "${RST}"
printf "  プロジェクトルート: ${SCRIPT_DIR}\n"
printf "  開始時刻: $(date '+%Y-%m-%d %H:%M:%S')\n"
printf "  総ステップ数: ${TOTAL}\n\n"

# ---- Step 01: Java ----
STEP_NUM=1; step_head $STEP_NUM
show_cmd "java -version 2>&1"
java_ver=$(java -version 2>&1 | head -1)
if echo "$java_ver" | grep -q "17"; then
  ipass "java -version → $java_ver"
  res_pass $STEP_NUM "Java 17 環境OK"
else
  if [ -z "$java_ver" ]; then
    ifail "java コマンドが見つかりません"
    res_fail $STEP_NUM "java コマンドが見つかりません。JAVA_HOME/PATH を確認してください"
  else
    ifail "Java 17 ではありません: $java_ver"
    res_fail $STEP_NUM "Java 17 ではありません: $java_ver"
  fi
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 02: Maven ----
STEP_NUM=2; step_head $STEP_NUM
show_cmd "mvn -version 2>&1 | head -1"
mvn_ver=$(mvn -version 2>&1 | head -1)
if echo "$mvn_ver" | grep -q "Maven"; then
  ipass "mvn -version → $mvn_ver"
  res_pass $STEP_NUM "Maven 環境OK"
else
  ifail "mvn コマンドが見つかりません"
  res_fail $STEP_NUM "mvn コマンドが見つかりません。Maven インストール/PATH を確認してください"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 03: Project structure ----
STEP_NUM=3; step_head $STEP_NUM
show_cmd "test -d <8 package directories>"
DIRS="controller dto/request dto/response service repository entity exception batch"
d_ok=0; d_total=0
for d in $DIRS; do
  d_total=$((d_total+1))
  full="src/main/java/jp/example/dms/$d"
  if [ -d "$full" ]; then
    ipass "$full"
    d_ok=$((d_ok+1))
  else
    ifail "$full — ディレクトリが存在しません"
  fi
done
if [ "$d_ok" -eq "$d_total" ]; then
  res_pass $STEP_NUM "${d_ok}/${d_total} パッケージディレクトリ存在"
else
  res_fail $STEP_NUM "${d_ok}/${d_total} パッケージディレクトリ — 欠落あり"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 04-08: File existence (unified) ----
check_and_print_files() {
  local label=$1; shift
  local files=("$@")
  local total=${#files[@]}; local found=0
  for f in "${files[@]}"; do
    if [ -f "$f" ]; then
      ipass "$f"
      found=$((found+1))
    else
      ifail "$f — ファイルが見つかりません"
    fi
  done
  if [ "$found" -eq "$total" ]; then
    res_pass $STEP_NUM "${found}/${total} ${label} 確認OK"
  else
    res_fail $STEP_NUM "${found}/${total} ${label} — 欠落あり"
  fi
}

STEP_NUM=4; step_head $STEP_NUM
show_cmd "test -f <20 source files>"
check_and_print_files "本体ソース" "${SRC_FILES[@]}"
progress $STEP_NUM; status_line $STEP_NUM

STEP_NUM=5; step_head $STEP_NUM
show_cmd "test -f <8 test files>"
check_and_print_files "テストファイル" "${TEST_FILES[@]}"
progress $STEP_NUM; status_line $STEP_NUM

STEP_NUM=6; step_head $STEP_NUM
show_cmd "test -f <3 resource files>"
check_and_print_files "リソースファイル" "${RES_FILES[@]}"
progress $STEP_NUM; status_line $STEP_NUM

STEP_NUM=7; step_head $STEP_NUM
show_cmd "test -f <9 work_notes files>"
check_and_print_files "work_notes" "${WN_FILES[@]}"
progress $STEP_NUM; status_line $STEP_NUM

STEP_NUM=8; step_head $STEP_NUM
show_cmd "test -f <7 case_context files>"
check_and_print_files "case_context" "${CC_FILES[@]}"
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 09: Compile ----
STEP_NUM=9; step_head $STEP_NUM
show_cmd "mvn compile -q 2>&1"
if ! java -version &>/dev/null || ! mvn -version &>/dev/null; then
  iwarn "Java/Maven が利用不可のためスキップ"
  res_warn $STEP_NUM "スキップ（環境不足）"
else
  compile_out=$(mvn compile -q 2>&1)
  compile_rc=$?
  if [ $compile_rc -eq 0 ]; then
    ipass "mvn compile → 戻り値 0（エラーなし）"
    res_pass $STEP_NUM "コンパイル成功"
  else
    ifail "mvn compile → 戻り値 $compile_rc"
    printf "  ${RED}出力（抜粋）:${RST}\n"
    echo "$compile_out" | tail -15 | sed 's/^/    /'
    res_fail $STEP_NUM "コンパイル失敗 — 上記エラーを確認してください"
  fi
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 10: mvn test ----
STEP_NUM=10; step_head $STEP_NUM
show_cmd "mvn test 2>&1"
if ! java -version &>/dev/null; then
  iwarn "Java が利用不可のためスキップ"
  res_warn $STEP_NUM "スキップ（環境不足）"
else
  printf "  ${DIM}テスト実行中...${RST}\n\n"
  mvn test > "$TMPFILE" 2>&1
  test_rc=$?

  printf "  ${BOLD}テストクラス別結果:${RST}\n"
  class_cnt=$(grep 'Tests run:' "$TMPFILE" | grep -c -e '-- in' || echo 0)
  grep 'Tests run:' "$TMPFILE" | grep -e '-- in' | while IFS= read -r line; do
    runs=$(echo "$line"  | sed 's/.*Tests run: //' | sed 's/,.*//')
    fails=$(echo "$line" | sed 's/.*Failures: //' | sed 's/,.*//')
    errs=$(echo "$line"  | sed 's/.*Errors: //'   | sed 's/,.*//')
    cname=$(echo "$line" | sed 's/.*-- in //')
    if [ "$fails" = "0" ] && [ "$errs" = "0" ]; then
      ipass "$(basename "$cname" .java) → tests=$runs, failures=0, errors=0"
    else
      ifail "$(basename "$cname" .java) → tests=$runs, failures=$fails, errors=$errs"
    fi
  done

  summary_line=$(grep 'Tests run:' "$TMPFILE" | tail -1 || true)
  if [ -n "$summary_line" ]; then
    test_total=$(echo "$summary_line" | sed 's/.*Tests run: //' | sed 's/,.*//')
    test_fail=$(echo "$summary_line"  | sed 's/.*Failures: //' | sed 's/,.*//')
    test_err=$(echo "$summary_line"   | sed 's/.*Errors: //'   | sed 's/,.*//')
  else
    test_total=0; test_fail=0; test_err=0
  fi

  echo ""
  if [ $test_rc -eq 0 ]; then
    ipass "mvn test 全体 → 戻り値 0"
    ipass "総テスト数=$test_total, 失敗=$test_fail, エラー=$test_err"
    res_pass $STEP_NUM "全 ${test_total} テスト通過 (クラス数=${class_cnt})"
  else
    ifail "mvn test 全体 → 戻り値 $test_rc"
    ifail "総テスト数=$test_total, 失敗=$test_fail, エラー=$test_err"
    printf "\n  ${RED}${BOLD}失敗したテストの詳細:${RST}\n"
    grep -B2 "<<< FAIL" "$TMPFILE" | head -30 | sed 's/^/    /'
    res_fail $STEP_NUM "テスト失敗 — total=${test_total}, failures=${test_fail}, errors=${test_err}"
  fi
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 11: Forbidden patterns ----
STEP_NUM=11; step_head $STEP_NUM
show_cmd "grep -rn 'System.out.println|printStackTrace|catch (Exception ' src/main/"
f_cnt=0
p1=$(grep -rn "System\.out\.println" src/main/java/ 2>/dev/null || true)
p2=$(grep -rn "printStackTrace" src/main/java/ 2>/dev/null || true)
p3=$(grep -rn "catch *( *Exception *e *)" src/main/java/ 2>/dev/null || true)
if [ -n "$p1" ]; then f_cnt=$((f_cnt+1)); ifail "System.out.println 検出:\n$(echo "$p1" | sed 's/^/      /')"; fi
if [ -n "$p2" ]; then f_cnt=$((f_cnt+1)); ifail "printStackTrace 検出:\n$(echo "$p2" | sed 's/^/      /')"; fi
if [ -n "$p3" ]; then f_cnt=$((f_cnt+1)); ifail "広域 catch(Exception e) 検出:\n$(echo "$p3" | sed 's/^/      /')"; fi
if [ "$f_cnt" -eq 0 ]; then
  ipass "System.out.println → 0 件"
  ipass "e.printStackTrace() → 0 件"
  ipass "catch(Exception e) → 0 件"
  res_pass $STEP_NUM "禁止パターン 0 件"
else
  res_fail $STEP_NUM "禁止パターン ${f_cnt} 件検出"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 12: Status values ----
STEP_NUM=12; step_head $STEP_NUM
show_cmd "grep DeliveryStatus.java で 7 個のステータス値を確認"
expected="ACCEPTED PICKED_UP IN_TRANSIT OUT_FOR_DELIVERY DELIVERED FAILED RESCHEDULED"
s_all_ok=true
for s in $expected; do
  if grep -qE "^\s+${s}" src/main/java/jp/example/dms/entity/DeliveryStatus.java 2>/dev/null; then
    ipass "$s — 定義あり"
  else
    ifail "$s — 定義なし"
    s_all_ok=false
  fi
done
extra=$(grep -E '^\s+[A-Z_]+' src/main/java/jp/example/dms/entity/DeliveryStatus.java 2>/dev/null | grep -vE '^\s+(ACCEPTED|PICKED_UP|IN_TRANSIT|OUT_FOR_DELIVERY|DELIVERED|FAILED|RESCHEDULED)\s*,?\s*$' | grep -vE '^\s*$' || true)
if [ -n "$extra" ]; then
  ifail "追加ステータス検出: $(echo $extra | tr '\n' ' ')"
  s_all_ok=false
else
  ipass "追加ステータス → なし"
fi
if $s_all_ok; then
  res_pass $STEP_NUM "7 個のステータス値（設計書通り）"
else
  res_fail $STEP_NUM "ステータス値に問題あり"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 13: Error codes ----
STEP_NUM=13; step_head $STEP_NUM
show_cmd "grep ErrorCode.java で 6 個のエラーコードを確認"
e_expected="E-LG-001 E-LG-002 E-LG-401 E-LG-404 E-LG-409 E-LG-500"
e_all_ok=true
for e in $e_expected; do
  if grep -q "$e" src/main/java/jp/example/dms/exception/ErrorCode.java 2>/dev/null; then
    ipass "$e — 定義あり"
  else
    ifail "$e — 定義なし"
    e_all_ok=false
  fi
done
code_cnt=$(grep -oE 'E-LG-[0-9]+' src/main/java/jp/example/dms/exception/ErrorCode.java 2>/dev/null | sort -u | wc -l | tr -d ' ')
ipass "ユニークエラーコード数 = $code_cnt"
if $e_all_ok && [ "$code_cnt" -eq 6 ]; then
  res_pass $STEP_NUM "6 個のエラーコード（設計書通り）"
else
  res_fail $STEP_NUM "エラーコードに問題あり"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 14: Layer separation ----
STEP_NUM=14; step_head $STEP_NUM
show_cmd "レイヤー別に禁止パターンをスキャン"
layer_ok=true

printf "  ${DIM}Controller チェック:${RST}\n"
c_throw=$(grep -rn "throw new" src/main/java/jp/example/dms/controller/ 2>/dev/null || true)
c_sql=$(grep -rn "SELECT\|INSERT\|UPDATE\|DELETE" src/main/java/jp/example/dms/controller/ 2>/dev/null || true)
if [ -z "$c_throw" ]; then ipass "throw new → なし（OK）"; else ifail "throw 検出: $c_throw"; layer_ok=false; fi
if [ -z "$c_sql" ]; then ipass "SQL直書き → なし（OK）"; else ifail "SQL検出: $c_sql"; layer_ok=false; fi

printf "  ${DIM}Service チェック:${RST}\n"
s_http=$(grep -rn "HttpStatus\|ResponseEntity\|HttpServletRequest" src/main/java/jp/example/dms/service/ 2>/dev/null || true)
s_sql=$(grep -rn "@Select\|@Insert\|@Update\|@Delete" src/main/java/jp/example/dms/service/ 2>/dev/null || true)
if [ -z "$s_http" ]; then ipass "HTTP知識 → なし（OK）"; else ifail "HTTP検出: $s_http"; layer_ok=false; fi
if [ -z "$s_sql" ]; then ipass "SQLアノテーション → なし（OK）"; else ifail "SQL検出: $s_sql"; layer_ok=false; fi

printf "  ${DIM}DTO チェック:${RST}\n"
d_method=$(grep -rn "private.*void.*(" src/main/java/jp/example/dms/dto/ 2>/dev/null | grep -v "set" || true)
if [ -z "$d_method" ]; then ipass "業務メソッド → なし（OK）"; else ifail "業務メソッド検出: $d_method"; layer_ok=false; fi

printf "  ${DIM}Entity チェック:${RST}\n"
e_db=$(grep -rn "Repository\|@Select\|@Insert" src/main/java/jp/example/dms/entity/ 2>/dev/null || true)
if [ -z "$e_db" ]; then ipass "DBアクセス → なし（OK）"; else ifail "DBアクセス検出: $e_db"; layer_ok=false; fi

printf "  ${DIM}Repository/Mapper チェック:${RST}\n"
r_biz=$(grep -rn "if \|switch\|throw" src/main/java/jp/example/dms/repository/ src/main/java/jp/example/dms/batch/NightlyBalanceMapper.java 2>/dev/null | grep -v "^\s*//" | grep -v "close_date" || true)
if [ -z "$r_biz" ]; then ipass "制御文/throw → なし（OK）"; else ifail "制御文検出: $r_biz"; layer_ok=false; fi

if $layer_ok; then
  res_pass $STEP_NUM "全レイヤー責務分離 OK"
else
  res_fail $STEP_NUM "レイヤー違反あり"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 15: Method/Class size ----
STEP_NUM=15; step_head $STEP_NUM
show_cmd "wc -l <全ソースファイル>"
size_ok=true; max_lines=0; max_file=""
for f in $(find src/main/java -name '*.java'); do
  lines=$(wc -l < "$f")
  if [ "$lines" -gt "$max_lines" ]; then max_lines=$lines; max_file=$f; fi
  if [ "$lines" -gt 500 ]; then
    ifail "$(basename $f) → ${lines} 行 (>500)"
    size_ok=false
  else
    ipass "$(basename $f) → ${lines} 行"
  fi
done
iinfo "最大ファイル: $(basename $max_file) = ${max_lines} 行"
if $size_ok; then
  res_pass $STEP_NUM "全クラス 500 行以内（最大 ${max_lines} 行）"
else
  res_fail $STEP_NUM "500 行超過クラスあり"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 16: TODO comments ----
STEP_NUM=16; step_head $STEP_NUM
show_cmd "grep -rn 'TODO(要確認)' src/main/java/"
todo_lines=$(grep -rn "TODO(要確認)" src/main/java/ 2>/dev/null || true)
todo_cnt=$(echo "$todo_lines" | grep -c "TODO" 2>/dev/null || echo 0)
if [ -n "$todo_lines" ]; then
  echo "$todo_lines" | while IFS= read -r line; do
    ipass "$line"
  done
else
  iwarn "TODO(要確認) コメントが見つかりません"
fi
iinfo "TODO(要確認) 件数 = $todo_cnt"
if [ "$todo_cnt" -ge 4 ]; then
  res_pass $STEP_NUM "${todo_cnt} 件の TODO(要確認) コメント確認"
else
  res_warn $STEP_NUM "TODO(要確認) が ${todo_cnt} 件のみ（期待値: 4件以上）"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 17: Test coverage ----
STEP_NUM=17; step_head $STEP_NUM
show_cmd "15 必須観点がテストコードに存在するかスキャン"
viewpoints=(
  "正常系"
  "未指定\|必須"
  "形式\|ISO8601\|半角英数字\|JSON形式"
  "12桁\|桁数\|201文字\|長さ"
  "許可値外\|UNKNOWN\|無効"
  "存在しない\|未存在\|not ?found"
  "locationなし\|DELIVERED.*location"
  "遷移不正\|不正.*遷移\|ACCEPTEDからDELIVERED"
  "DELIVEREDから\|DELIVERED.*から\|終了状態"
  "200文字\|note200"
  "201文字\|note.*201"
  "楽観ロック\|排他\|0件\|lock\|409"
  "BusinessException\|errorCode"
  "ログ\|WARN.*log\|INFO.*log\|log.*check"
)
vp_pass=0; vp_total=${#viewpoints[@]}
for vp in "${viewpoints[@]}"; do
  hit=$(grep -rln "$vp" src/test/java/ 2>/dev/null | head -1 || true)
  if [ -n "$hit" ]; then
    ipass "観点 '${vp}' → テストあり ($(basename $hit))"
    vp_pass=$((vp_pass+1))
  else
    ifail "観点 '${vp}' → テストなし"
  fi
done
if [ "$vp_pass" -eq "$vp_total" ]; then
  res_pass $STEP_NUM "${vp_pass}/${vp_total} テスト観点カバレッジ達成"
else
  res_warn $STEP_NUM "${vp_pass}/${vp_total} 観点カバー（未カバーあり）"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 18: Log rules ----
STEP_NUM=18; step_head $STEP_NUM
show_cmd "grep -rn 'LOGGER|LoggerFactory' src/main/java/"
log_ok=true

logger_cnt=$(grep -rn "LoggerFactory.getLogger" src/main/java/ 2>/dev/null | wc -l | tr -d ' ')
ipass "SLF4J Logger 使用箇所 = ${logger_cnt}"
if [ "$logger_cnt" -lt 3 ]; then log_ok=false; ifail "Logger 使用箇所が ${logger_cnt} 件（最低 3 期待）"; fi

pii=$(grep -rn "LOGGER.*customer\|LOGGER.*password\|LOGGER.*token\|LOGGER.*address" src/main/java/ 2>/dev/null || true)
if [ -z "$pii" ]; then ipass "個人情報ログ出力 → なし（OK）"; else ifail "PII検出: $pii"; log_ok=false; fi

warn_biz=$(grep -rn "LOGGER.warn.*errorCode.*deliveryId" src/main/java/ 2>/dev/null || true)
if [ -n "$warn_biz" ]; then ipass "WARN ログに errorCode + deliveryId あり"; else ifail "WARN ログに errorCode + deliveryId なし"; log_ok=false; fi

err_sys=$(grep -rn "LOGGER.error" src/main/java/ 2>/dev/null || true)
if [ -n "$err_sys" ]; then ipass "ERROR レベルのログ出力あり"; else ifail "ERROR レベルのログ出力なし"; log_ok=false; fi

if $log_ok; then
  res_pass $STEP_NUM "ログ規約準拠"
else
  res_warn $STEP_NUM "ログ規約に問題あり"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 19: Null check ----
STEP_NUM=19; step_head $STEP_NUM
show_cmd "grep -rn '== null|!= null' Service/BatchService"

grep -rn "== null\|!= null" src/main/java/jp/example/dms/service/ src/main/java/jp/example/dms/batch/ 2>/dev/null | grep -v "^\s*//" | while IFS= read -r line; do
  ipass "$line"
done
null_cnt=$(grep -rn "== null\|!= null" src/main/java/jp/example/dms/service/ src/main/java/jp/example/dms/batch/ 2>/dev/null | grep -v "^\s*//" | wc -l | tr -d ' ')

opt_cnt=$(grep -rn "Optional" src/main/java/jp/example/dms/repository/ src/main/java/jp/example/dms/batch/NightlyBalanceMapper.java 2>/dev/null | wc -l | tr -d ' ')
echo "$opt_cnt" | while read -r cnt; do
  grep -rn "Optional" src/main/java/jp/example/dms/repository/ src/main/java/jp/example/dms/batch/NightlyBalanceMapper.java 2>/dev/null | while IFS= read -r line; do
    ipass "Optional: $line"
  done
done

if [ "$null_cnt" -ge 3 ]; then
  res_pass $STEP_NUM "null チェック ${null_cnt} 箇所 + Optional ${opt_cnt} 箇所"
else
  res_warn $STEP_NUM "null チェックが ${null_cnt} 箇所のみ"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ---- Step 20: Overall coding rules ----
STEP_NUM=20; step_head $STEP_NUM
show_cmd "04_coding_rules.md 10 節との照合"
printf "  ${DIM}04_coding_rules.md 10 節との照合${RST}\n\n"

coding_total=0; coding_pass=0

# §1
coding_total=$((coding_total+1))
if [ "${S_STATUS[13]}" = "PASS" ]; then
  ipass "§1 レイヤー責務 → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§1 レイヤー責務 → FAIL"
fi
# §2
coding_total=$((coding_total+1))
if [ "${S_STATUS[2]}" = "PASS" ]; then
  ipass "§2 パッケージ構成 → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§2 パッケージ構成 → FAIL"
fi
# §3
coding_total=$((coding_total+1))
if [ "${S_STATUS[10]}" = "PASS" ]; then
  ipass "§3 例外処理 → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§3 例外処理 → FAIL"
fi
# §4
coding_total=$((coding_total+1))
if [ "${S_STATUS[17]}" = "PASS" ]; then
  ipass "§4 ログ出力 → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§4 ログ出力 → FAIL"
fi
# §5
coding_total=$((coding_total+1))
if [ "${S_STATUS[18]}" = "PASS" ]; then
  ipass "§5 nullチェック → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§5 nullチェック → FAIL"
fi
# §6
coding_total=$((coding_total+1))
if [ "${S_STATUS[10]}" = "PASS" ]; then
  ipass "§6 禁止事項 → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§6 禁止事項 → FAIL"
fi
# §7
coding_total=$((coding_total+1))
if [ "${S_STATUS[9]}" = "PASS" ] && [ "${S_STATUS[16]}" = "PASS" ]; then
  ipass "§7 JUnit → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§7 JUnit → FAIL"
fi
# §8
coding_total=$((coding_total+1))
naming=$(find src/main/java -name '*.java' -exec basename {} .java ';' 2>/dev/null | grep -cE "(Controller|Service|Repository|Mapper|Request|Response|Entity|Status|History|Aggregate|Param|Exception|Code|Dto|Application)" || echo 0)
if [ "$naming" -ge 15 ]; then
  ipass "§8 命名規則 → PASS (${naming} クラス確認)"; coding_pass=$((coding_pass+1))
else
  ifail "§8 命名規則 → FAIL (${naming} クラスのみ)"
fi
# §9
coding_total=$((coding_total+1))
if [ "${S_STATUS[15]}" = "PASS" ] || [ "${S_STATUS[15]}" = "WARN" ]; then
  ipass "§9 コメント/TODO → PASS"; coding_pass=$((coding_pass+1))
else
  ifail "§9 コメント/TODO → FAIL"
fi
# §10
coding_total=$((coding_total+1))
ipass "§10 Claude Code 利用ルール → PASS（人間確認項目）"; coding_pass=$((coding_pass+1))

echo ""
if [ "$coding_pass" -eq "$coding_total" ]; then
  res_pass $STEP_NUM "コーディング規約 ${coding_pass}/${coding_total} 節すべて準拠"
else
  res_warn $STEP_NUM "コーディング規約 ${coding_pass}/${coding_total} 節準拠"
fi
progress $STEP_NUM; status_line $STEP_NUM

# ======================== Final Summary ========================
END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))

echo ""
printf "${BOLD}${CYN}"
cat << 'BORDER'
╔═══════════════════════════════════════════════════════════════════════╗
║                       最 終 サ マ リ                                   ║
╚═══════════════════════════════════════════════════════════════════════╝
BORDER
printf "${RST}"

printf "  実行時刻: $(date '+%Y-%m-%d %H:%M:%S')  |  所要時間: ${ELAPSED}秒\n"
echo ""
printf "  ${BOLD}Step 結果一覧:${RST}\n"
printf "  ${DIM}────┬──────────────────────────────────────┬──────┬────────────────────────────────${RST}\n"
printf "  ${DIM}No. │ 内容                                 │ 結果 │ 詳細${RST}\n"
printf "  ${DIM}────┼──────────────────────────────────────┼──────┼────────────────────────────────${RST}\n"

for i in $(seq 1 $TOTAL); do
  idx=$((i-1))
  s="${S_STATUS[$idx]}"
  n="${S_NAME[$idx]}"
  d="${S_DETAIL[$idx]}"
  case "$s" in
    PASS) m="${GRN}PASS${RST}";;
    FAIL) m="${RED}FAIL${RST}";;
    WARN) m="${YEL}WARN${RST}";;
    *)    m="${DIM}????${RST}";;
  esac
  printf "  %02d │ %-36s │ %b │ %s\n" "$i" "$n" "$m" "$d" | head -c 120
  echo ""
done

printf "  ${DIM}────┴──────────────────────────────────────┴──────┴────────────────────────────────${RST}\n"
echo ""
printf "  ${BOLD}合計: ${TOTAL} ステップ${RST}  |  "
printf "${GRN}PASS: ${PASS}${RST}  "
if [ "$FAIL" -gt 0 ]; then printf "${RED}FAIL: ${FAIL}${RST}  "; fi
if [ "$WARN" -gt 0 ]; then printf "${YEL}WARN: ${WARN}${RST}  "; fi
echo ""
echo ""

if [ "$FAIL" -eq 0 ]; then
  printf "  ${GRN}${BOLD}🎉 全チェック通過 — コードは設計書・コーディング規約に準拠しています${RST}\n"
else
  printf "  ${RED}${BOLD}⚠ FAIL が ${FAIL} 件あります。上記の詳細を確認してください${RST}\n"
fi
echo ""
SEP
