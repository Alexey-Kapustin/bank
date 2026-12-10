-- One-time upgrade of the legacy Int64 table with ingestion stopped.
CREATE TABLE default.movements_decimal (
    operation UUID, kind LowCardinality(String), amount Decimal(19,2), millis Int64
) ENGINE = ReplacingMergeTree ORDER BY operation;

INSERT INTO default.movements_decimal
SELECT operation, kind, divideDecimal(toDecimal128(amount, 0), toDecimal128(100, 0), 2), millis
FROM default.movements FINAL;

RENAME TABLE default.movements TO default.movements_minor_units,
             default.movements_decimal TO default.movements;
