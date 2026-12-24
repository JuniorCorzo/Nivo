-- Migration: V15
-- Seeds active Meta WhatsApp Business Cloud API UTILITY notification templates (language: es, POSITIONAL).
-- Each template_reference MUST match the approved template name in Meta WhatsApp Manager, and the placeholder
-- order in `body` maps 1-to-1 to Meta positional parameters {{1}}, {{2}}, ...

INSERT INTO notification_templates (
    id, name, event_type, channel, template_reference, body,
    is_active, created_at, updated_at
)
VALUES
    ('4f51c0d1-6f32-4a48-9b7a-100000000001',
     'WhatsApp Ticket Opened', 'TICKET_OPENED', 'WHATSAPP',
     'nivo_ticket_opened',
     'Hola {{userName}}, registramos el ingreso de tu vehículo {{ticketSubject}} en {{companyName}} el {{createdAt}}. Tu número de ticket es {{ticketNumber}}. Puedes consultar tu comprobante en {{ctaUrl}}. Gracias por usar nuestro servicio.',
     TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('4f51c0d1-6f32-4a48-9b7a-100000000002',
     'WhatsApp Ticket Closed', 'TICKET_CLOSED', 'WHATSAPP',
     'nivo_ticket_closed',
     'Hola {{userName}}, tu ticket {{ticketNumber}} para el vehículo {{ticketSubject}} en {{companyName}} fue cerrado el {{closedAt}}. Resumen: {{resolutionSummary}}. Gracias por usar nuestro servicio.',
     TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('4f51c0d1-6f32-4a48-9b7a-100000000003',
     'WhatsApp Payment Checkout', 'PAYMENT_CHECKOUT', 'WHATSAPP',
     'nivo_payment_checkout',
     'Hola {{userName}}, tienes un pago pendiente en {{companyName}} por {{paymentAmount}} {{paymentCurrency}} (Ref. {{paymentReference}}). Completa tu pago antes del {{dueDate}} en el siguiente enlace: {{ctaUrl}}. Gracias por usar nuestro servicio.',
     TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('4f51c0d1-6f32-4a48-9b7a-100000000004',
     'WhatsApp Payment Completed', 'PAYMENT_COMPLETED', 'WHATSAPP',
     'nivo_payment_completed',
     'Hola {{userName}}, tu pago en {{companyName}} fue confirmado. Monto: {{paymentAmount}} en moneda {{paymentCurrency}}, medio de pago {{paymentMethod}}, fecha {{paymentDate}}, referencia {{paymentReference}}. Comprobante registrado.',
     TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    event_type = EXCLUDED.event_type,
    channel = EXCLUDED.channel,
    template_reference = EXCLUDED.template_reference,
    body = EXCLUDED.body,
    is_active = EXCLUDED.is_active,
    updated_at = CURRENT_TIMESTAMP;
