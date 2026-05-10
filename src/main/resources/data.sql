DELETE FROM deliveries;
DELETE FROM BAL_HIST;
DELETE FROM TXN_DAILY;
DELETE FROM ACCT_MST;

INSERT INTO deliveries (delivery_id, status, updated_at, location_lat, location_lng, note)
VALUES ('100000000001', 'ACCEPTED', TIMESTAMP '2026-05-09 09:00:00', NULL, NULL, NULL);

INSERT INTO deliveries (delivery_id, status, updated_at, location_lat, location_lng, note)
VALUES ('100000000002', 'OUT_FOR_DELIVERY', TIMESTAMP '2026-05-09 10:00:00', NULL, NULL, NULL);

INSERT INTO deliveries (delivery_id, status, updated_at, location_lat, location_lng, note)
VALUES ('100000000003', 'DELIVERED', TIMESTAMP '2026-05-09 11:00:00', 35.681236, 139.767125, '配達完了');

INSERT INTO ACCT_MST (account_id, customer_id, open_date, close_date)
VALUES ('A00000000000001', 'C00000000000001', DATE '2026-01-01', NULL);

INSERT INTO ACCT_MST (account_id, customer_id, open_date, close_date)
VALUES ('A00000000000002', 'C00000000000002', DATE '2026-01-01', NULL);

INSERT INTO ACCT_MST (account_id, customer_id, open_date, close_date)
VALUES ('A00000000000003', 'C00000000000003', DATE '2026-01-01', DATE '2026-05-01');

INSERT INTO TXN_DAILY (txn_id, account_id, txn_type, amount, txn_date, created_at)
VALUES ('T000000000000000001', 'A00000000000001', 'DEPOSIT', 1000.00, DATE '2026-05-09', TIMESTAMP '2026-05-09 09:00:00');

INSERT INTO TXN_DAILY (txn_id, account_id, txn_type, amount, txn_date, created_at)
VALUES ('T000000000000000002', 'A00000000000001', 'WITHDRAW', 300.00, DATE '2026-05-09', TIMESTAMP '2026-05-09 10:00:00');

INSERT INTO TXN_DAILY (txn_id, account_id, txn_type, amount, txn_date, created_at)
VALUES ('T000000000000000003', 'A00000000000002', 'DEPOSIT', 500.00, DATE '2026-05-09', TIMESTAMP '2026-05-09 11:00:00');

INSERT INTO TXN_DAILY (txn_id, account_id, txn_type, amount, txn_date, created_at)
VALUES ('T000000000000000004', 'A00000000000003', 'DEPOSIT', 999.00, DATE '2026-05-09', TIMESTAMP '2026-05-09 12:00:00');

INSERT INTO BAL_HIST (account_id, balance_date, balance, processed_at)
VALUES ('A00000000000001', DATE '2026-05-08', 1000.00, TIMESTAMP '2026-05-09 22:35:00');

INSERT INTO BAL_HIST (account_id, balance_date, balance, processed_at)
VALUES ('A00000000000001', DATE '2026-05-09', 1000.00, TIMESTAMP '2026-05-10 22:35:00');
