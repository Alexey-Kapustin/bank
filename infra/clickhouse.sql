CREATE TABLE IF NOT EXISTS default.movements (
    operation UUID, kind LowCardinality(String), amount Decimal(19,2), millis Int64
) ENGINE = ReplacingMergeTree ORDER BY operation;
