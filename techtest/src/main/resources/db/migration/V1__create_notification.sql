-- Inicializar tabla de notificaciones
CREATE TABLE notifications (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient varchar(255) NOT NULL,
    channel varchar(7) NOT NULL,
    subject varchar(255) NOT NULL,
    body text NOT NULL,
    priority varchar(6) NOT NULL,
    metadata jsonb,
    created_at timestamptz NOT NULL DEFAULT now(),
    status varchar(11) NOT NULL DEFAULT 'PENDING',
    attempts integer NOT NULL DEFAULT 0,
    next_attempt_at timestamptz,
    locked_at timestamptz,
    last_error text
);

-- Crear índice para optimizar consultas de despacho encontrando las notificaciones pendientes para enviar
CREATE INDEX idx_notifications_dispatch ON notifications(status, next_attempt_at);