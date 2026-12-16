ALTER TABLE quotes
    ADD COLUMN IF NOT EXISTS version bigint NOT NULL DEFAULT 0;

ALTER TABLE job_requests
    ADD COLUMN IF NOT EXISTS version bigint NOT NULL DEFAULT 0;

CREATE UNIQUE INDEX IF NOT EXISTS uk_quotes_job_worker
    ON quotes(job_request_id, worker_id);
