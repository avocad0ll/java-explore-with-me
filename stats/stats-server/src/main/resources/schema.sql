CREATE TABLE IF NOT EXISTS endpoint_hits (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    app TEXT NOT NULL,
    uri TEXT NOT NULL,
    ip TEXT NOT NULL,
    hit_time TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS endpoint_hits_hit_time_idx ON endpoint_hits (hit_time);
