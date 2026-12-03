CREATE TABLE IF NOT EXISTS endpoint_hits (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    app VARCHAR(100) NOT NULL,
    uri VARCHAR(2048) NOT NULL,
    ip VARCHAR(45) NOT NULL,
    hit_time TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

-- Upgrade existing databases without truncating stored values.
DO '
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = ''endpoint_hits''
          AND column_name IN (''app'', ''uri'', ''ip'')
          AND data_type = ''text''
    ) THEN
        LOCK TABLE endpoint_hits IN ACCESS EXCLUSIVE MODE;

        IF EXISTS (
            SELECT 1 FROM endpoint_hits
            WHERE char_length(app) > 100 OR char_length(uri) > 2048 OR char_length(ip) > 45
        ) THEN
            RAISE EXCEPTION ''Existing endpoint_hits values exceed the new length limits''
                USING ERRCODE = ''22001'';
        END IF;

        ALTER TABLE endpoint_hits
            ALTER COLUMN app TYPE VARCHAR(100),
            ALTER COLUMN uri TYPE VARCHAR(2048),
            ALTER COLUMN ip TYPE VARCHAR(45);
    END IF;
END;
';

CREATE INDEX IF NOT EXISTS endpoint_hits_hit_time_idx ON endpoint_hits (hit_time);
