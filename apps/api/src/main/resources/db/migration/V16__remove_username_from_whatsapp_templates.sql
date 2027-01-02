-- Migration: V16
-- Removes {{userName}} from WhatsApp UTILITY templates so messages greet cleanly ("Hola, ...")
-- without a fallback name while driver accounts are not yet enabled.
-- Requires re-approving the updated templates in Meta WhatsApp Manager (1 fewer positional param).

UPDATE notification_templates
SET
    body = 'Hola, registramos el ingreso de tu vehículo {{ticketSubject}} en {{companyName}} el {{createdAt}}. Tu número de ticket es {{ticketNumber}}. Puedes consultar tu comprobante en {{ctaUrl}}. Gracias por usar nuestro servicio.',
    updated_at = CURRENT_TIMESTAMP
WHERE id = '4f51c0d1-6f32-4a48-9b7a-100000000001';

UPDATE notification_templates
SET
    body = 'Hola, tu ticket {{ticketNumber}} para el vehículo {{ticketSubject}} en {{companyName}} fue cerrado el {{closedAt}}. Resumen: {{resolutionSummary}}. Gracias por usar nuestro servicio.',
    updated_at = CURRENT_TIMESTAMP
WHERE id = '4f51c0d1-6f32-4a48-9b7a-100000000002';

UPDATE notification_templates
SET
    body = 'Hola, tienes un pago pendiente en {{companyName}} por {{paymentAmount}} {{paymentCurrency}} (Ref. {{paymentReference}}). Completa tu pago antes del {{dueDate}} en el siguiente enlace: {{ctaUrl}}. Gracias por usar nuestro servicio.',
    updated_at = CURRENT_TIMESTAMP
WHERE id = '4f51c0d1-6f32-4a48-9b7a-100000000003';

UPDATE notification_templates
SET
    body = 'Hola, tu pago en {{companyName}} fue confirmado. Monto: {{paymentAmount}} en moneda {{paymentCurrency}}, medio de pago {{paymentMethod}}, fecha {{paymentDate}}, referencia {{paymentReference}}. Comprobante registrado.',
    updated_at = CURRENT_TIMESTAMP
WHERE id = '4f51c0d1-6f32-4a48-9b7a-100000000004';
