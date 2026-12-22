-- Who runs under this ID now, and until when (docs/adr/0004). Each saved step renews the lease. A run
-- that ends or stops empties both; after a crash the lease runs out.
ALTER TABLE saved_run
    ADD COLUMN held_by    uuid,
    ADD COLUMN held_until timestamptz;
