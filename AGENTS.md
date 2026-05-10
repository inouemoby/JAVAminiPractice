# AGENTS.md — Z.HW Business Hard Rules

This repository is a SIer Java mini-case learning project. The current learner/profile is **Z.HW**.

When assisting in this repository, always apply the following hard rules before generating design notes, Java code, JUnit, review comments, or interview answers.

## 0. Priority Rules

1. Do **not** invent requirements.
2. If a rule is not stated in the design documents, mark it as `要確認`.
3. Do **not** add fields, statuses, APIs, DB columns, error codes, test cases, or business flows unless the project documents explicitly define them.
4. For Z.HW, prioritize the **financial nightly balance batch / SQL / large data** story in interview-oriented answers, while still understanding the common logistics API case.
5. AI-generated code must be controlled by design documents, DB design, error policy, coding rules, and test viewpoints. Never describe it as “AI did everything.”

---

# 1. Common Case: Delivery Status Update API Hard Rules

## 1.1 API Scope

Only the following API is in scope:

```text
PUT /api/v1/deliveries/{deliveryId}/status
```

Do not add:

- delivery registration API
- delivery inquiry API
- delivery list API
- customer web screen
- authentication implementation
- AWS / Kubernetes / CI/CD
- external system integration
- load/performance test implementation

## 1.2 Allowed Delivery Status Values

Only these status values are valid:

```text
ACCEPTED
PICKED_UP
IN_TRANSIT
OUT_FOR_DELIVERY
DELIVERED
FAILED
RESCHEDULED
```

Do not add statuses such as `CANCELLED`, `RETURNED`, or `ON_HOLD`.

## 1.3 Allowed Status Transitions

Only the following transitions are valid:

```text
ACCEPTED         -> PICKED_UP
PICKED_UP        -> IN_TRANSIT
IN_TRANSIT       -> OUT_FOR_DELIVERY
OUT_FOR_DELIVERY -> DELIVERED
OUT_FOR_DELIVERY -> FAILED
FAILED           -> RESCHEDULED
RESCHEDULED      -> OUT_FOR_DELIVERY
```

`DELIVERED` is terminal. It cannot transition to any other status.

Invalid transitions must return:

```text
HTTP 400 / E-LG-002
```

## 1.4 Request Validation Rules

`deliveryId`:

```text
required
path parameter
fixed 12 characters
half-width alphanumeric
primary key of deliveries
```

Invalid `deliveryId` format:

```text
HTTP 400 / E-LG-001
```

Nonexistent `deliveryId`:

```text
HTTP 404 / E-LG-404
```

`status`:

```text
required
max 20 characters
must be one of the allowed status values
```

`updatedAt`:

```text
required
ISO8601 format
terminal/device-side timestamp
```

`location.lat` and `location.lng`:

```text
required only when requested status is DELIVERED
lat range: -90 to 90
lng range: -180 to 180
```

Missing location for `DELIVERED`:

```text
HTTP 400 / E-LG-001
```

`note`:

```text
optional
max 200 characters
```

Do not change `note` to 100 characters.

## 1.5 FAILED Note Rule

Whether `note` is required when status is `FAILED` is **not defined**.

Always mark as:

```text
要確認：FAILED の場合 note を必須にするかは設計書に記載がないため確認する。
```

Do not implement or document `FAILED note required` as a confirmed rule.

## 1.6 DB Rules

Only this table is in scope:

```text
deliveries
```

Columns:

```text
delivery_id
status
updated_at
location_lat
location_lng
note
```

Primary key:

```text
delivery_id
```

Do not add DB columns such as:

```text
version
driver_id
customer_id
address
created_at
```

Unless explicitly framed as `要確認`.

## 1.7 Repository / Mapper Rules

Core DB operations:

```text
selectById
updateStatus
```

Repository / Mapper must perform DB access only. No business logic, status transition logic, or HTTP handling.

## 1.8 Optimistic Lock Rule

The project requires optimistic locking conflict handling:

```text
HTTP 409 / E-LG-409
```

Because the DB design has no `version` column, the current design basis is:

```sql
WHERE delivery_id = #{deliveryId}
  AND updated_at = #{currentUpdatedAt}
```

If update count is 0:

```text
HTTP 409 / E-LG-409
```

Adding a `version` column is not allowed unless marked as:

```text
要確認：楽観ロックを updated_at 比較で実装するか、version カラムを追加するか確認する。
```

## 1.9 Error Code Rules

Only these error codes are valid:

| HTTP | Code | Meaning |
|---|---|---|
| 400 | E-LG-001 | required/format/length/value validation error |
| 400 | E-LG-002 | invalid status transition |
| 401 | E-LG-401 | authentication error handled by API gateway, not app layer |
| 404 | E-LG-404 | deliveryId not found |
| 409 | E-LG-409 | optimistic lock conflict |
| 500 | E-LG-500 | system error |

Do not invent new error codes.

## 1.10 Exception Classification

Business errors:

```text
E-LG-001
E-LG-002
E-LG-404
E-LG-409
```

Use:

```text
BusinessException
```

System errors:

```text
E-LG-500
```

Use:

```text
SystemException
```

Do not classify invalid status transitions as system errors.

## 1.11 Layering Rules

Controller:

```text
request reception
Bean Validation
call Service
return response
```

Controller must not contain business logic or DB access.

DTO:

```text
data container only
```

DTO must not contain business methods.

Service:

```text
business rules
status value validation
status transition validation
DELIVERED location check
existence check
optimistic lock result handling
transaction boundary
BusinessException throwing
```

Service must not write SQL directly.

Repository / Mapper:

```text
DB access only
```

Entity:

```text
represents one DB row
```

Entity must not contain DB access methods.

## 1.12 Coding Rules

Use:

```text
Java 17
Spring Boot 3.x
Jakarta Bean Validation
SLF4J
package jp.example.dms
```

Forbidden:

```text
System.out.println
e.printStackTrace()
swallowing exceptions
unnecessary broad catch(Exception e)
magic numbers without constants
features not present in design documents
```

Size limits:

```text
1 method <= 100 lines
1 class <= 500 lines
```

Logs:

```text
INFO: start/end
WARN: business error
ERROR: system error
```

Never log:

```text
personal information
tokens
passwords
customer name
address
```

## 1.13 JUnit Rules

Use:

```text
Controller: @WebMvcTest + MockMvc
Service: JUnit 5 + Mockito
Repository: H2 optional
```

Test method naming:

```text
methodName_条件_期待結果
```

Do not use `if` branches inside `@Test` methods.

Required viewpoints include:

```text
normal case
required validation
format validation
length validation
invalid status value
deliveryId not found
DELIVERED without location
invalid transition
cannot transition from DELIVERED
note 200 chars OK
note 201 chars NG
optimistic lock conflict
DB update check
BusinessException check
log check
```

---

# 2. Z.HW Main Case: Financial Nightly Balance Batch Hard Rules

Z.HW should emphasize this case for interview answers.

## 2.1 Batch Scope

Batch name:

```text
NightlyBalanceBatch / 夜間残高集計バッチ
```

Purpose:

```text
Aggregate previous business day's transaction data and reflect it into balance history table BAL_HIST.
```

Users / downstream usage:

```text
back office
balance inquiry
report output
```

## 2.2 Startup / Schedule Rules

Job management:

```text
JP1 jobnet
```

Schedule:

```text
every business day 22:30
```

Execution:

```text
shell -> java -jar nightly-balance-batch.jar
Spring Batch
```

Time constraints:

```text
standard: within 45 minutes
maximum: within 90 minutes
exceeding maximum triggers alert
```

Downstream dependency:

```text
report batch starts at 23:30
```

## 2.3 Input Table: TXN_DAILY

Columns:

```text
txn_id varchar(20) PK
account_id varchar(15)
txn_type varchar(10)
amount decimal(15,2)
txn_date date
created_at timestamp
```

Allowed transaction types:

```text
DEPOSIT
WITHDRAW
```

Meaning:

```text
DEPOSIT: add to balance
WITHDRAW: subtract from balance
```

Index:

```text
idx_txn_daily_date_account (txn_date, account_id)
```

Use it by filtering:

```text
txn_date = previous business day
```

Do not design a full historical scan.

## 2.4 Input Table: ACCT_MST

Columns:

```text
account_id varchar(15) PK
customer_id varchar(15)
open_date date
close_date date
```

Active account rule:

```text
close_date IS NULL means active
closed accounts are excluded
```

JOIN key:

```text
TXN_DAILY.account_id = ACCT_MST.account_id
```

## 2.5 Output Table: BAL_HIST

Columns:

```text
account_id varchar(15)
balance_date date
balance decimal(15,2)
processed_at timestamp
```

Primary key:

```text
(account_id, balance_date)
```

## 2.6 Batch Processing Flow

Confirmed flow:

```text
1. Fetch transactions for previous business day
2. Join account master by account_id
3. Exclude closed accounts
4. Aggregate by account_id
5. Calculate balance
6. Upsert into BAL_HIST
7. Send completion notification
```

Balance concept:

```text
balance = previous_balance + SUM(DEPOSIT amount) - SUM(WITHDRAW amount)
```

Use:

```sql
GROUP BY account_id
```

## 2.7 Upsert / Idempotency Rules

Use upsert as the reference design:

```text
if (account_id, balance_date) exists: update
else: insert
```

Purpose:

```text
rerun/idempotency
same business date executed twice must lead to the same result
```

Possible SQL forms depend on DB product:

```text
MERGE
INSERT ... ON DUPLICATE KEY UPDATE
```

DB product is not defined. Mark concrete SQL dialect as `要確認` when needed.

Alternative `delete + insert` is not a confirmed rule. Mark as:

```text
要確認：リラン方式を upsert にするか、delete + insert にするか確認する。
```

## 2.8 Recovery Rules

If abnormal termination occurs:

```text
rerun from the beginning is possible if idempotency is ensured
```

If BAL_HIST already has target date records:

```text
upsert overwrites them
```

If input table/data is insufficient:

```text
alert and possibly manually rerun next morning
```

## 2.9 Performance / Large Data Rules

Expected volume:

```text
TXN_DAILY: about 2 million rows
ACCT_MST: about 500 thousand rows
```

Must consider:

```text
EXPLAIN
index usage
join strategy
avoid loading all rows into Java memory
Spring Batch chunk processing / streaming
DB-side aggregation
```

Important indexes:

```text
TXN_DAILY(txn_date, account_id)
ACCT_MST(account_id) PK
BAL_HIST(account_id, balance_date) PK
```

JOIN strategies to mention:

```text
hash join
nested loop
```

Always say execution plan is checked with `EXPLAIN`.

## 2.10 Z.HW Interview Emphasis

For Z.HW, emphasize:

```text
financial back-office batch
Java / MyBatis / SQL
large data processing
EXPLAIN and indexes
upsert and idempotency
rerun handling
downstream report batch impact
not loading all data into memory
C++ large data processing experience applied to Java batch
```

---

# 3. Global 要確認 List

Always mark these as `要確認` unless the user provides new confirmed design material:

```text
FAILED status: whether note is required
optimistic lock: updated_at comparison or version column
DB connection failure: whether retry is required
batch rerun method: upsert or delete + insert
concrete DB dialect for MERGE / upsert
whether personal-info log checking belongs to UT or integration test
batch transaction boundary: partial commit or full rollback
previous business day calculation: whether holiday calendar is used
```
