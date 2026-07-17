CREATE EXTENSION IF NOT EXISTS pg_cron;

SELECT cron.unschedule('purge-deleted-users-daily')
WHERE EXISTS (
    SELECT 1
    FROM cron.job
    WHERE jobname = 'purge-deleted-users-daily'
);

SELECT cron.schedule(
    'purge-deleted-users-daily',
    '0 3 * * *',
    $$SELECT purge_deleted_users(INTERVAL '30 days');$$
);
