ALTER TABLE sms_messages
    ADD COLUMN IF NOT EXISTS branch_code varchar(20);

ALTER TABLE audit_logs
    ADD COLUMN IF NOT EXISTS branch_code varchar(20);

WITH single_branch_customer AS (
    SELECT c.customer_no, MIN(a.branch_code) AS branch_code
    FROM customers c
    JOIN accounts a ON a.customer_id = c.id
    WHERE a.branch_code IS NOT NULL
    GROUP BY c.customer_no
    HAVING COUNT(DISTINCT a.branch_code) = 1
)
UPDATE sms_messages m
SET branch_code = c.branch_code
FROM single_branch_customer c
WHERE m.branch_code IS NULL
  AND m.customer_no = c.customer_no;

UPDATE sms_messages m
SET branch_code = a.branch_code
FROM alert_records a
WHERE m.branch_code IS NULL
  AND m.related_type = 'AlertRecord'
  AND m.related_id = a.reference;

UPDATE audit_logs l
SET branch_code = u.branch_code
FROM app_users u
WHERE l.branch_code IS NULL
  AND l.actor_username = u.username;

CREATE INDEX IF NOT EXISTS idx_sms_messages_branch_created
    ON sms_messages (branch_code, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_logs_branch_created
    ON audit_logs (branch_code, created_at DESC);
