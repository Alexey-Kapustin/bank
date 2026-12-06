CREATE TABLE IF NOT EXISTS default.movements (
    operation UUID, kind LowCardinality(String), amount Int64, millis Int64
) ENGINE = ReplacingMergeTree ORDER BY operation;
