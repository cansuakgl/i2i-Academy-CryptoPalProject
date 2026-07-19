DO $migration$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_available_extensions
        WHERE name = 'pg_cron'
    ) THEN
        BEGIN
            CREATE EXTENSION IF NOT EXISTS pg_cron;

            PERFORM cron.unschedule('purge-deleted-users-daily')
            WHERE EXISTS (
                SELECT 1
                FROM cron.job
                WHERE jobname = 'purge-deleted-users-daily'
            );

            PERFORM cron.schedule(
                'purge-deleted-users-daily',
                '0 3 * * *',
                'SELECT purge_deleted_users(INTERVAL ''30 days'');'
            );
        EXCEPTION
            WHEN OTHERS THEN
                RAISE NOTICE 'Skipping pg_cron deleted-user purge schedule setup: %', SQLERRM;
        END;
    ELSE
        RAISE NOTICE 'pg_cron is not available in this PostgreSQL instance; skipping deleted-user purge schedule setup.';
    END IF;
END;
$migration$;
