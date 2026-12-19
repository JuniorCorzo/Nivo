export const PWA_TEXTS = {
  install: {
    actionLabel: "Instalar",
    description:
      "Agrega Nivo a tu dispositivo para abrirlo rápido en modo aplicación.",
    dismissAriaLabel: "Descartar aviso de instalación",
    title: "Instalar Nivo",
  },
  offline: {
    description:
      "Algunas acciones en tiempo real no estarán disponibles hasta recuperar la red.",
    title: "Sin conexión a internet",
  },
  unrecoverable: {
    actionLabel: "Recargar",
    description:
      "Ocurrió un error al cargar la versión en caché. Recarga para continuar.",
    title: "Error de aplicación",
  },
  update: {
    actionLabel: "Actualizar",
    description: "Hay una nueva versión de Nivo lista para usar.",
    dismissAriaLabel: "Posponer actualización",
    title: "Nueva versión disponible",
  },
} as const;
