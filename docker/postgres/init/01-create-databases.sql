-- Runs once on first Postgres init (mounted into /docker-entrypoint-initdb.d).
-- One database per service; logical replication (wal_level=logical, set via the container
-- command) lets Debezium capture each service's outbox_events table.
CREATE DATABASE order_db;
CREATE DATABASE product_db;
CREATE DATABASE payment_db;
