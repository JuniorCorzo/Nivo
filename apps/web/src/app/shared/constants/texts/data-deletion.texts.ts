export const DATA_DELETION_TEXTS = {
  backToPrivacy: "Volver a la Política de Privacidad",
  badge: "Derechos ARCO · Ley 1581",
  pageTitle: "Solicitud de Eliminación de Datos | Nivo",
  statusLabels: {
    COMPLETED: "Completada",
    IN_REVIEW: "En revisión",
    PENDING_VERIFICATION: "Pendiente de verificación",
    REJECTED: "Rechazada",
    VERIFIED: "Verificada",
  },
  statusLookup: {
    description:
      "Ingresa el código de seguimiento y el correo electrónico asociado para consultar el avance de tu solicitud.",
    emailLabel: "Correo electrónico registrado",
    emailPlaceholder: "tu@correo.com",
    errorMessage:
      "No encontramos una solicitud que coincida con ese código y correo electrónico.",
    resultLabels: {
      createdAt: "Radicada",
      resolvedAt: "Resuelta",
      status: "Estado actual",
      trackingCode: "Código de seguimiento",
      updatedAt: "Última actualización",
      verifiedAt: "Verificada",
    },
    submitButton: "Consultar estado",
    title: "Consultar estado de una solicitud",
    trackingCodeLabel: "Código de seguimiento",
    trackingCodePlaceholder: "ARCO-XXXXXXXX",
  },
  submitForm: {
    confirmationBody:
      "Hemos registrado tu solicitud de eliminación o anonimización de datos. Conserva tu código de seguimiento para consultar el estado y revisa tu correo electrónico para confirmar tu identidad.",
    confirmationTitle: "Solicitud radicada correctamente",
    description:
      "Completa este formulario para solicitar la eliminación o anonimización de tus datos personales conforme a nuestra Política de Privacidad.",
    emailHint:
      "Usaremos este correo únicamente para verificar tu identidad y notificarte el avance.",
    emailLabel: "Correo electrónico",
    emailPlaceholder: "tu@correo.com",
    errorMessage:
      "No fue posible radicar tu solicitud. Verifica los datos e intenta nuevamente.",
    fullNameLabel: "Nombre completo (opcional)",
    fullNamePlaceholder: "Ej. Ana Pérez",
    licensePlateLabel: "Placa del vehículo (opcional)",
    licensePlatePlaceholder: "Ej. ABC123",
    newRequestButton: "Radicar otra solicitud",
    reasonLabel: "Motivo de la solicitud (opcional)",
    reasonPlaceholder:
      "Describe brevemente qué datos deseas eliminar o anonimizar.",
    submitButton: "Radicar solicitud",
    title: "Radicar nueva solicitud",
    trackingCodeLabel: "Tu código de seguimiento",
    validationEmail: "Ingresa un correo electrónico válido.",
  },
  subtitle:
    "Ejerce tu derecho de supresión o anonimización de datos personales. Recibirás un código de seguimiento para verificar tu identidad y consultar el estado del trámite.",
  title: "Solicitud de Eliminación de Datos",
  verification: {
    errorMessage:
      "El enlace de verificación es inválido o ha expirado. Radica una nueva solicitud si aún requieres el trámite.",
    errorTitle: "No se pudo verificar la solicitud",
    loadingMessage: "Verificando tu identidad...",
    successBody:
      "Tu solicitud ha sido verificada correctamente y pasará a revisión por nuestro equipo de privacidad.",
    successTitle: "Identidad verificada",
    trackingCodeLabel: "Código de seguimiento",
  },
} as const;
