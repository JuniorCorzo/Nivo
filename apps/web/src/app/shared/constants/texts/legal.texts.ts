export const LEGAL_TEXTS = {
  layout: {
    backToHome: "Volver al inicio",
    brandAriaLabel: "Nivo - Ir al inicio",
    copyright: "© 2026 Nivo. Todos los derechos reservados.",
    footerNavAriaLabel: "Enlaces legales",
    privacyLink: "Política de Privacidad",
  },
  privacyPolicy: {
    contactEmail: "nivo@angelcorzo.dev",
    dataCategories: [
      {
        category: "Cuenta y autenticación",
        examples:
          "Nombre completo, correo electrónico, rol, contraseña cifrada e invitaciones de equipo.",
        purpose:
          "Crear y administrar cuentas, controlar el acceso por roles y gestionar invitaciones dentro de cada parqueadero.",
        retention:
          "Mientras la cuenta esté activa. Actualmente la eliminación se maneja mediante borrado lógico y la anonimización o purga definitiva se realiza manualmente bajo solicitud del titular.",
      },
      {
        category: "Operación de parqueaderos y vehículos",
        examples:
          "Número de placa, país de la placa, plaza asignada, fecha/hora de ingreso y salida, y fotografía del vehículo (si aplica).",
        purpose:
          "Emitir comprobantes digitales, calcular tarifas, gestionar la ocupación en tiempo real y resolver reclamaciones operativas.",
        retention:
          "Se conserva mientras la relación con el parqueadero cliente esté vigente o hasta que se solicite su eliminación o anonimización. Actualmente no hay borrado automático programado de tickets ni fotografías.",
      },
      {
        category: "Contacto para comprobantes",
        examples:
          "Número telefónico o correo electrónico proporcionado al momento del ingreso o reserva.",
        purpose:
          "Enviar comprobantes de parqueo, alertas y confirmaciones de servicio por correo electrónico o WhatsApp.",
        retention:
          "Se conserva vinculado al ticket, reserva o registro de notificación hasta que el titular solicite su supresión. Actualmente no existe depuración automática programada.",
      },
      {
        category: "Pagos y facturación",
        examples:
          "Monto pagado, método de pago, fecha y referencia de transacción del proveedor.",
        purpose:
          "Conciliar ingresos, generar reportes operativos y cumplir obligaciones contables y tributarias.",
        retention:
          "Se conserva durante la vigencia de la cuenta y mientras exista obligación contable o tributaria aplicable (referencia legal en Colombia: 5 años).",
      },
      {
        category: "Datos técnicos y monitoreo",
        examples:
          "Registros de errores de la aplicación, métricas de rendimiento y metadatos básicos del navegador.",
        purpose:
          "Detectar fallos, proteger la seguridad del servicio y mejorar la estabilidad de la plataforma.",
        retention:
          "Sujeto a la retención configurada en la plataforma de monitoreo de errores (Sentry) cuando esté habilitada en producción.",
      },
    ],
    effectiveDate: "22 de diciembre de 2026",
    metaLabels: {
      contact: "Canal de privacidad",
      effectiveDate: "Vigencia",
      version: "Versión",
    },
    pageTitle: "Política de Privacidad y Tratamiento de Datos | Nivo",
    rights: [
      {
        description:
          "Conocer qué datos personales tuyos almacenamos, cómo los usamos y obtener copia de los mismos.",
        title: "Acceso",
      },
      {
        description:
          "Solicitar la actualización o corrección de datos inexactos, incompletos o desactualizados.",
        title: "Rectificación",
      },
      {
        description:
          "Solicitar la eliminación o anonimización de tus datos cuando no exista obligación legal de conservarlos.",
        title: "Eliminación",
      },
      {
        description:
          "Revocar la autorización otorgada para el tratamiento de datos no indispensables para la ejecución del servicio.",
        title: "Revocatoria",
      },
    ],
    sections: [
      {
        id: "responsable",
        paragraphs: [
          "Nivo actúa como responsable del tratamiento de los datos personales de los administradores y usuarios registrados en la plataforma, y como encargado respecto de los datos operativos (placas, comprobantes y números de contacto) registrados por cada parqueadero cliente.",
          "Actualmente el registro público de cuentas está deshabilitado: los conductores no necesitan crear una cuenta y el único dato de contacto que se solicita de forma opcional es el número telefónico o correo electrónico para hacer llegar el comprobante digital del ticket.",
          "Esta política aplica a todos los servicios web, comprobantes digitales y canales de notificación ofrecidos por Nivo.",
        ],
        title: "1. Responsable del tratamiento y alcance",
      },
      {
        id: "datos-recolectados",
        paragraphs: [
          "Recolectamos únicamente los datos necesarios para operar parqueaderos digitales, emitir comprobantes y mantener la seguridad de las cuentas. No vendemos ni comercializamos información personal con terceros.",
          "Estado actual de retención: los plazos automáticos de purga y anonimización están en implementación. Mientras tanto, la conservación y eliminación de datos personales se gestionan mediante borrado lógico y atención manual de solicitudes del titular.",
        ],
        title: "2. Datos personales recolectados y retención",
      },
      {
        bullets: [
          "Autenticar usuarios, gestionar permisos por rol y aislar de forma segura la información de cada parqueadero (multi-tenant).",
          "Registrar entradas, salidas, reservas, cálculo de tarifas y emisión de comprobantes digitales accesibles mediante enlace o código QR.",
          "Enviar notificaciones operativas y comprobantes por correo electrónico o WhatsApp cuando el usuario o conductor proporciona sus datos de contacto.",
          "Generar reportes financieros, arqueos de caja y conciliaciones de pago para el propietario o administrador del parqueadero.",
          "Prevenir fraude, diagnosticar incidentes técnicos y cumplir obligaciones legales vigentes.",
        ],
        id: "finalidad",
        paragraphs: [
          "Los datos personales recolectados se utilizan estrictamente para las siguientes finalidades:",
        ],
        title: "3. Finalidad del tratamiento",
      },
      {
        bullets: [
          "Ejecución de la relación contractual: necesario para prestar el servicio de gestión de parqueaderos y emitir comprobantes.",
          "Consentimiento del titular: otorgado al crear una cuenta, aceptar esta política o suministrar un número de contacto para notificaciones.",
          "Obligación legal: conservación de soportes contables, tributarios y respuestas a autoridades competentes.",
          "Interés legítimo: protección de la integridad de la plataforma, prevención de abusos y monitoreo técnico.",
        ],
        id: "base-legal",
        paragraphs: [
          "El tratamiento de datos personales se fundamenta en la Ley 1581 de 2012 (Régimen General de Protección de Datos Personales en Colombia), el Decreto 1377 de 2013 y las demás normas aplicables según la jurisdicción del usuario.",
        ],
        title: "4. Base legal del tratamiento",
      },
      {
        id: "seguridad-terceros",
        paragraphs: [
          "Aplicamos medidas técnicas y organizativas acordes con el riesgo, incluyendo cifrado en tránsito (HTTPS/TLS), hash seguro de contraseñas, aislamiento lógico por inquilino y control de acceso basado en roles.",
          "Podemos apoyarnos en proveedores encargados de infraestructura en la nube, envío de correos y mensajes (WhatsApp/Email), procesamiento de pagos y monitoreo de errores, quienes actúan bajo acuerdos de confidencialidad y solo procesan datos según nuestras instrucciones.",
        ],
        title: "5. Seguridad y terceros encargados",
      },
      {
        id: "derechos",
        paragraphs: [
          "Como titular de los datos puedes ejercer en cualquier momento tus derechos de habeas data y ARCO:",
        ],
        title: "6. Derechos del titular",
      },
      {
        id: "contacto",
        paragraphs: [
          "Para consultas, reclamos, rectificaciones o solicitudes de eliminación de datos personales, escríbenos al canal oficial de privacidad indicando tu nombre, correo electrónico o identificador del ticket asociado y la descripción de tu solicitud.",
          "Atendemos consultas en un plazo máximo de diez (10) días hábiles y reclamos en un plazo máximo de quince (15) días hábiles desde su recepción.",
          "Nos reservamos el derecho de actualizar esta política para reflejar cambios normativos o mejoras del servicio. Cualquier cambio relevante se publicará en esta misma página indicando su nueva versión y fecha de vigencia.",
        ],
        title: "7. Canales de contacto y vigencia",
      },
    ],
    subtitle:
      "Información clara sobre qué datos personales recolectamos en Nivo, para qué los usamos, cuánto tiempo los conservamos y cómo ejercer tus derechos.",
    tableHeaders: {
      category: "Categoría",
      examples: "Datos incluidos",
      purpose: "Finalidad",
      retention: "Retención",
    },
    title: "Política de Tratamiento y Privacidad de Datos",
    tocTitle: "Contenido",
    version: "1.0",
  },
} as const;
