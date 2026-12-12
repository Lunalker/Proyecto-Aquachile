/**
 * Contenido de los recorridos internos de AquaChile.
 * Los selectores corresponden a elementos existentes en las pantallas actuales.
 * Los pasos que dependen de registros reales se resuelven desde enlaces visibles.
 */
const pasosAnalista = [
  {
    path: '/',
    selector: '.sidebar-menu nav',
    mobileSelector: '.mobile-menu-trigger',
    titulo: 'Navegación del espacio de trabajo',
    descripcion: 'El menú reúne las secciones habilitadas para ANALISTA: panel general, ofertas laborales, registro de candidatos, solicitudes y calendario. Las opciones disponibles dependen de tu rol.',
  },
  {
    path: '/',
    selector: '.kpi-grid',
    titulo: 'Resumen del proceso',
    descripcion: 'El panel presenta indicadores de candidatos y solicitudes, con su distribución entre pendientes, en proceso y finalizadas. Es una vista general para priorizar el seguimiento.',
  },
  {
    path: '/',
    selector: 'section[aria-label="Listado de candidatos"]',
    titulo: 'Candidatos registrados',
    descripcion: 'Consulta los registros, busca por nombre, cargo o correo y accede a la ficha del candidato. Desde aquí también puedes iniciar una nueva solicitud cuando corresponda.',
  },
  {
    fromLinkSelector: 'section[aria-label="Listado de candidatos"] a[href^="/candidatos/"]',
    selector: '.page-heading',
    titulo: 'Ficha del candidato',
    descripcion: 'La ficha reúne los antecedentes registrados y permite consultar el estado del proceso. Cuando exista una solicitud o evaluación, aquí también se muestra la información relacionada.',
    omitirSiNoHayEnlace: true,
  },
  {
    fromLinkSelector: 'a[href^="/documentos/"]',
    selector: 'section[aria-label="Archivo de currículum"]',
    titulo: 'Currículum y análisis asistido',
    descripcion: 'Desde Documentos / CV puedes consultar o adjuntar el currículum. Para archivos PDF, el Analista puede solicitar el análisis con IA y revisar los antecedentes extraídos antes de validarlos.',
    omitirSiNoHayEnlace: true,
  },
  {
    pathFromStep: 4,
    selector: 'section[aria-label="Revisión humana del análisis IA"]',
    titulo: 'Revisión de resultados de IA',
    descripcion: 'Cuando existe un análisis, revisa la matriz de requisitos, las evidencias y los estados de cumplimiento. La IA es un apoyo: verifica los antecedentes y valida la información antes de ponerla a disposición del Evaluador.',
    omitirSiNoHayRuta: true,
    omitirSiNoExiste: true,
  },
  {
    path: '/nuevo-candidato',
    selector: '.page-heading',
    titulo: 'Registro de candidatos',
    descripcion: 'Este formulario permite incorporar candidatos al sistema y registrar sus antecedentes. Completa la información disponible y guarda el registro antes de crear una solicitud.',
  },
  {
    path: '/ofertas',
    selector: 'section[aria-label="Listado administrativo de ofertas"]',
    titulo: 'Gestión de ofertas laborales',
    descripcion: 'Administra las vacantes desde este módulo: crea y edita ofertas, consulta sus cupos y controla su publicación o despublicación en el portal público.',
  },
  {
    path: '/solicitudes',
    selector: 'section[aria-label="Listado de solicitudes"]',
    titulo: 'Seguimiento de solicitudes',
    descripcion: 'Consulta responsables, fechas y estados de las solicitudes. Como ANALISTA, puedes revisar las fichas y los CV asociados; el registro de la evaluación final corresponde al EVALUADOR.',
  },
  {
    path: '/calendario',
    selector: 'section[aria-label="Calendario mensual de entrevistas"]',
    titulo: 'Calendario de citas',
    descripcion: 'Revisa las entrevistas agendadas por fecha, selecciona un día para ver sus detalles y abre la vista correspondiente en Google Calendar cuando esté disponible.',
  },
];

const pasosEvaluador = [
  {
    path: '/solicitudes',
    selector: '.sidebar-menu nav',
    mobileSelector: '.mobile-menu-trigger',
    titulo: 'Acceso a tu bandeja de evaluaciones',
    descripcion: 'Tu espacio de trabajo se centra en la bandeja de evaluaciones. El menú y las rutas disponibles se adaptan al rol EVALUADOR.',
  },
  {
    path: '/solicitudes',
    selector: '.kpi-grid',
    titulo: 'Estado de las solicitudes',
    descripcion: 'Los indicadores resumen el volumen de solicitudes y su estado: pendientes, en proceso y finalizadas. Úsalos como referencia para organizar tu trabajo.',
  },
  {
    path: '/solicitudes',
    selector: '.filter-panel',
    titulo: 'Búsqueda y filtros',
    descripcion: 'Filtra la bandeja por nombre, cargo, responsable, estado o fecha de solicitud para localizar el proceso que necesitas revisar.',
  },
  {
    path: '/solicitudes',
    selector: 'section[aria-label="Listado de solicitudes"]',
    titulo: 'Bandeja de evaluaciones',
    descripcion: 'La tabla muestra los datos principales y el estado de cada solicitud. En los procesos que aún no están finalizados, selecciona «Gestionar» para abrir la evaluación.',
  },
  {
    fromLinkSelector: 'section[aria-label="Listado de solicitudes"] a[href^="/evaluar/"]',
    selector: 'section[aria-label="Datos del candidato registrados por el analista"]',
    titulo: 'Antecedentes del candidato',
    descripcion: 'En esta pantalla encontrarás la ficha y los datos de la solicitud registrados por el Analista. También puedes abrir el CV adjunto desde el acceso disponible en esta sección.',
    omitirSiNoHayEnlace: true,
  },
  {
    fromLinkSelector: 'section[aria-label="Datos del candidato registrados por el analista"] a[href^="/documentos/"]',
    selector: 'section[aria-label="Archivo de currículum"]',
    titulo: 'Consulta del currículum',
    descripcion: 'Aquí puedes consultar y descargar el CV asociado. El EVALUADOR tiene acceso de consulta: la carga, ejecución y validación del análisis de IA corresponden al ANALISTA.',
    omitirSiNoHayEnlace: true,
  },
  {
    pathFromStep: 4,
    selector: 'section[aria-label="Antecedentes documentales validados"]',
    titulo: 'Resultados documentales validados',
    descripcion: 'Revisa la formación, experiencia, evidencias y matriz de requisitos previamente validada por el Analista. Estos antecedentes complementan tu evaluación profesional.',
    omitirSiNoHayRuta: true,
  },
  {
    pathFromStep: 4,
    selector: 'form.panel.form-panel',
    titulo: 'Registro de la evaluación',
    descripcion: 'Registra el estado de la solicitud, la categoría del evaluado y las observaciones psicolaborales. La decisión y sus conclusiones son responsabilidad del Evaluador. Guarda únicamente cuando hayas completado la revisión.',
    omitirSiNoHayRuta: true,
  },
];

export function obtenerPasosTutorial(rol) {
  if (rol === 'ANALISTA') return pasosAnalista;
  if (rol === 'EVALUADOR') return pasosEvaluador;
  return [];
}

export function obtenerClaveLocalTutorial(usuario) {
  const identificador = usuario?.usuario || usuario?.username || usuario?.id;
  return identificador ? `aquachile:especialistas:tutorial:${String(identificador).trim().toLowerCase()}` : null;
}
