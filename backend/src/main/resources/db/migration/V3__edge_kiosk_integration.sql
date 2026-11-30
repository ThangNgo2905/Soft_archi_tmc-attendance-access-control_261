-- Edge Kiosk (:8090) Core ingestion and gate station alignment (Milestone 2)

INSERT INTO gate_stations (id, code, name, factory_code, direction, active)
VALUES
    ('22222222-2222-2222-2222-222222222011', 'BD-GATE-01', 'Edge Kiosk IN 01 - Binh Duong', 'Binh Duong', 'IN', TRUE),
    ('22222222-2222-2222-2222-222222222012', 'BD-GATE-OUT-01', 'Edge Kiosk OUT 01 - Binh Duong', 'Binh Duong', 'OUT', TRUE),
    ('22222222-2222-2222-2222-222222222013', 'LA-GATE-01', 'Edge Kiosk IN 01 - Long An', 'Long An', 'IN', TRUE),
    ('22222222-2222-2222-2222-222222222014', 'LA-GATE-OUT-01', 'Edge Kiosk OUT 01 - Long An', 'Long An', 'OUT', TRUE)
ON CONFLICT (code) DO NOTHING;

CREATE TABLE IF NOT EXISTS edge_kiosk_events (
    event_id          VARCHAR(100) PRIMARY KEY,
    transaction_id    VARCHAR(100) NOT NULL,
    sequence          INTEGER      NOT NULL,
    kiosk_id          VARCHAR(64)  NOT NULL,
    factory_id        VARCHAR(64)  NOT NULL,
    gate_id           VARCHAR(64)  NOT NULL,
    employee_code     VARCHAR(100) NOT NULL,
    direction         VARCHAR(10)  NOT NULL CHECK (direction IN ('IN', 'OUT')),
    state             VARCHAR(32)  NOT NULL,
    verification_mode VARCHAR(32)  NOT NULL,
    reason            VARCHAR(255) NOT NULL,
    occurred_at       TIMESTAMPTZ  NOT NULL,
    updated_at        TIMESTAMPTZ  NOT NULL,
    received_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_edge_kiosk_events_tx_seq UNIQUE (transaction_id, sequence)
);

CREATE INDEX IF NOT EXISTS idx_edge_kiosk_events_occurred
    ON edge_kiosk_events (occurred_at DESC);

CREATE OR REPLACE FUNCTION prevent_edge_kiosk_event_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'edge_kiosk_events is append-only; % is not allowed', TG_OP;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_edge_kiosk_events_append_only ON edge_kiosk_events;
CREATE TRIGGER trg_edge_kiosk_events_append_only
    BEFORE UPDATE OR DELETE ON edge_kiosk_events
    FOR EACH ROW
    EXECUTE FUNCTION prevent_edge_kiosk_event_mutation();

CREATE TABLE IF NOT EXISTS edge_kiosk_heartbeats (
    kiosk_id          VARCHAR(64) PRIMARY KEY,
    factory_id        VARCHAR(64) NOT NULL,
    gate_id           VARCHAR(64) NOT NULL,
    direction         VARCHAR(10) NOT NULL CHECK (direction IN ('IN', 'OUT')),
    pending_events    INTEGER     NOT NULL DEFAULT 0,
    last_heartbeat_at TIMESTAMPTZ NOT NULL,
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
