# AquaChile | Plataforma de Reclutamiento y Evaluación Psicolaboral

**MVP Full Stack · Proyecto de Vinculación con el Medio · Duoc UC · DSY1104 — Desarrollo Full Stack II · 2026**

> **Documento de referencia técnico-funcional para revisión.** Este repositorio contiene un prototipo académico desarrollado a partir del caso AquaChile. No constituye una plataforma corporativa oficial ni está certificado para operar procesos reales de selección. Todas las demostraciones deben utilizar cuentas, correos, currículums y antecedentes ficticios. No incorporar información personal real ni documentación confidencial de AquaChile.

---

## 1. Resumen ejecutivo

La plataforma busca centralizar etapas del proceso de reclutamiento y evaluación psicolaboral: publicación de ofertas, recepción de postulaciones, registro de candidatos, resguardo de currículums, análisis preliminar asistido por inteligencia artificial, creación y seguimiento de solicitudes, registro de evaluaciones y consulta de indicadores de gestión.

La solución está organizada como un monorepositorio con tres módulos de aplicación:

| Componente | Propósito | Tecnología |
|---|---|---|
| Panel interno | Gestión de Analistas y Evaluadores; supervisión de Jefatura | React |
| Portal público | Consulta de ofertas y envío de postulaciones | React |
| Backend y API | Autenticación, autorización, reglas de negocio, persistencia e integraciones | Java / Spring Boot |

La arquitectura utiliza un backend monolítico y una base de datos MySQL. El panel interno y el portal público consumen una API REST; las reglas de negocio y los controles de autorización se implementan en el servidor.

### Capacidades principales

- Administración de ofertas laborales y publicación en un portal público.
- Registro de candidatos y recepción de postulaciones con CV.
- Persistencia de datos y documentos asociados a las postulaciones.
- Autenticación JWT y autorización diferenciada para Analista, Evaluador y Jefatura.
- Gestión de solicitudes de evaluación, responsables, evaluadores, estados y plazos.
- Análisis de CV asistido por IA, con anonimización y revisión humana.
- Notificaciones por correo mediante SMTP o Brevo, según la configuración.
- Preparación de eventos mediante enlaces de Google Calendar con datos precargados.
- Dashboard de Jefatura con indicadores operativos, filtros, alertas y seguimiento.
- Tutorial guiado y contextual para perfiles Analista y Evaluador.
- API REST documentada mediante OpenAPI/Swagger.
- Pruebas automatizadas en el panel interno y backend, con reportes de cobertura.

### Estado de referencia

La rama `main` incluye la evolución más reciente revisada para esta documentación. El reporte de cobertura frontend versionado en `frontend-aquachile/coverage/` indica **85,73 % de cobertura de líneas**. El equipo informa que la ejecución de `mvnw clean verify` en backend cumple el umbral configurado de **85 %**; el reporte HTML JaCoCo no está incluido en el ZIP ni versionado en el repositorio, por lo que debe generarse y conservarse como evidencia de la ejecución.

**Importante:** la cobertura del panel interno no equivale a una suite automatizada para el portal público. El portal público no declara actualmente un conjunto propio de pruebas unitarias en su `package.json`; esta limitación se especifica en la sección de pruebas.

---

## 2. Contexto, objetivo y alcance

El MVP se desarrolla como parte del caso académico de Vinculación con el Medio de AquaChile. Su finalidad es demostrar una propuesta Full Stack que centralice tareas del proceso de postulación y evaluación psicolaboral.

El portal de empleos es una etapa del flujo; el propósito principal es apoyar la gestión interna de candidatos y solicitudes de evaluación, manteniendo trazabilidad y separación de permisos.

### Flujo funcional de referencia

1. **Administración de la oferta.** Un Analista registra una vacante y controla su publicación.
2. **Consulta pública.** Una persona postulante accede al portal sin iniciar sesión y revisa las ofertas disponibles.
3. **Postulación.** El postulante completa los datos solicitados y adjunta un CV ficticio.
4. **Registro y almacenamiento.** La API valida la solicitud, registra los antecedentes y vincula el documento con la postulación.
5. **Revisión inicial.** El Analista consulta la información y los documentos disponibles.
6. **Análisis asistido.** Cuando corresponde y el proveedor externo está configurado, se solicita un análisis preliminar del CV.
7. **Validación humana.** El Analista revisa el análisis y registra su validación antes de que pueda utilizarse como antecedente del proceso.
8. **Solicitud psicolaboral.** El Analista crea una solicitud, define el responsable, asigna un Evaluador y puede establecer una fecha límite.
9. **Evaluación.** El Evaluador consulta las solicitudes autorizadas, registra el resultado y actualiza el estado dentro de sus permisos.
10. **Seguimiento y supervisión.** El Analista mantiene asignaciones, plazos y citas; Jefatura consulta indicadores y alertas sin modificar evaluaciones.
11. **Notificación.** El servicio de correo puede enviar mensajes para los eventos contemplados, siempre que el proveedor esté configurado.

Este flujo describe el comportamiento del prototipo. No reemplaza ni define un procedimiento corporativo aprobado por AquaChile.

### Alcance académico y restricciones

- Se deben utilizar exclusivamente candidatos, correos, currículums y antecedentes ficticios.
- Las integraciones externas deben probarse con cuentas y credenciales de demostración autorizadas.
- No se debe conectar el prototipo a bases de datos, servicios, credenciales o archivos internos de AquaChile.
- La conexión real con Microsoft Entra ID y la infraestructura corporativa privada no forma parte de la implementación actual.
- El MVP requiere evaluación técnica, funcional, de seguridad y privacidad antes de cualquier piloto productivo.

---

## 3. Arquitectura de la solución

### 3.1 Vista lógica

```mermaid
flowchart TB
    subgraph Frontends
        A[Panel interno React]
        P[Portal público React]
    end

    subgraph Hosting
        V1[Vercel - Panel interno]
        V2[Vercel - Portal público]
    end

    subgraph BackendHosting
        R[Railway - API Spring Boot]
        DB[(MySQL)]
        FS[(Volumen privado para CV)]
    end

    subgraph ExternalServices
        G[Google Gemini]
        Q[Groq - alternativa]
        B[Brevo API / SMTP]
        C[Google Calendar - enlace prellenado]
    end

    A --> V1
    P --> V2
    V1 -->|Rewrite /api| R
    V2 -->|Rewrite /api| R
    R --> DB
    R --> FS
    R --> G
    R -. respaldo si está configurado .-> Q
    R --> B
    A -. abre enlace precargado .-> C
```

La figura representa la arquitectura y los destinos configurados en el repositorio. La disponibilidad efectiva de cada servicio depende de sus despliegues, credenciales, dominios, volúmenes y variables de entorno.

### 3.2 Componentes

**Panel interno — `frontend-aquachile/`**

Aplicación React privada para los perfiles ANALISTA, EVALUADOR y JEFATURA. Incluye autenticación, rutas protegidas, dashboards, gestión de ofertas, candidatos, documentos, análisis de CV, solicitudes, asignaciones, plazos, citas, evaluaciones y tutoriales por rol.

**Portal público — `portal-postulantes-aquachile/`**

Aplicación React independiente para consultar ofertas laborales publicadas, revisar sus detalles y enviar postulaciones con un CV. No requiere una sesión interna para las operaciones públicas habilitadas.

**Backend — `proyectoAquachile/`**

Aplicación monolítica Spring Boot que concentra controladores REST, DTO, entidades JPA, repositorios, servicios de negocio, seguridad, procesamiento documental, integración de correo y orquestación de IA.

**Persistencia — MySQL 8**

Almacena entidades del proceso, usuarios, ofertas, candidatos, postulaciones, solicitudes, evaluaciones, metadatos y contenido documental persistido.

**Almacenamiento documental**

Los CV se vinculan a las postulaciones y se resguardan mediante los mecanismos implementados por el backend. La configuración contempla el directorio físico `storage-cv` (o el valor definido por `AQUACHILE_STORAGE_DIR`) y datos documentales en la base de datos. En Railway se debe montar un volumen persistente en la ruta configurada.

**Servicios externos**

- Google Gemini como proveedor principal configurable para análisis asistido.
- Groq como proveedor alternativo configurable.
- Brevo mediante API HTTPS o SMTP para correo.
- Google Calendar mediante un enlace de plantilla con información precargada; no es una integración server-to-server con Calendar API.

### 3.3 Direcciones locales

| Servicio | Dirección local |
|---|---|
| Panel interno | `http://localhost:5173` |
| Portal público | `http://localhost:5174` |
| API REST | `http://localhost:8080/api` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| Health check | `http://localhost:8080/actuator/health` |
| MySQL | `localhost:3306` |

Estas direcciones son valores de desarrollo. Los servicios desplegados utilizan sus propios dominios y variables.

---

## 4. Tecnologías y dependencias

Las tecnologías y versiones base declaradas en los manifiestos revisados son:

| Capa | Tecnología | Uso |
|---|---|---|
| Panel interno | React 19 | Interfaz y componentes |
| Panel interno | Vite 8 | Servidor de desarrollo y build |
| Panel interno | React Router 7 | Navegación y rutas |
| Panel interno | Axios | Comunicación HTTP |
| Panel interno | Tailwind CSS 4 y CSS | Estilos |
| Portal público | React 19 y Vite 8 | Interfaz pública |
| Portal público | Axios | Consumo de API |
| Backend | Java 21 | Plataforma de ejecución |
| Backend | Spring Boot 4.1.1 | Aplicación y servicios |
| Backend | Spring Web MVC | Controladores REST |
| Backend | Spring Security | Autenticación y autorización |
| Backend | Spring Data JPA | Persistencia relacional |
| Backend | Spring Boot Mail | Transporte SMTP |
| Base de datos | MySQL 8 | Persistencia principal |
| Pruebas backend | JUnit, Spring Boot Test, Mockito | Pruebas unitarias y de integración |
| Pruebas panel | Vitest, React Testing Library, jest-dom, user-event | Pruebas de interfaz y lógica |
| Cobertura frontend | Vitest Coverage V8 | Reportes de cobertura |
| Cobertura backend | JaCoCo Maven Plugin 0.8.13 | Reporte y control de cobertura |
| Documentación API | Springdoc OpenAPI 3 / Swagger UI | Contrato y exploración de API |
| Procesamiento PDF | Apache PDFBox 3.0.3 | Extracción de texto |
| IA | Google Gemini y Groq | Análisis asistido |
| Correo | Brevo API HTTPS y SMTP | Envío de notificaciones |
| Contenedores | Docker y Docker Compose | Entorno local y empaquetado |
| Hosting frontend | Vercel | Despliegue de aplicaciones React |
| Hosting backend | Railway | Despliegue de Spring Boot y conexión a MySQL |

Las versiones exactas de dependencias se encuentran en `package.json`, `package-lock.json` y `pom.xml`. La tabla resume la tecnología principal y no sustituye esos manifiestos.

---

## 5. Módulos y capacidades funcionales

### 5.1 Panel interno

| Módulo | Capacidades |
|---|---|
| Autenticación | Inicio y cierre de sesión, consulta de sesión y control de rutas |
| Dashboard operativo | Indicadores de gestión para Analistas |
| Ofertas laborales | Crear, editar, publicar y despublicar vacantes |
| Candidatos | Registrar y consultar fichas |
| Postulaciones | Consultar los registros recibidos desde el portal público |
| Documentos y CV | Consultar, adjuntar, reemplazar y descargar documentos mediante rutas protegidas |
| Análisis de CV | Solicitar análisis asistido, consultar resultados y registrar validación humana |
| Requisitos de cargo | Consultar y administrar criterios utilizados en el análisis |
| Solicitudes | Crear solicitudes psicolaborales y consultar seguimiento |
| Asignaciones | Mantener responsable y Evaluador asignado |
| Gestión de plazos | Registrar y actualizar fechas límite; identificar atrasos y vencimientos próximos |
| Calendario de citas | Consultar citas registradas y actualizar su estado |
| Evaluaciones | Registrar resultados y actualizar estados según permisos |
| Notificaciones | Consultar notificaciones del panel |
| Tutorial guiado | Recorridos contextuales diferenciados para Analista y Evaluador |
| Dashboard de Jefatura | Indicadores agregados, filtros, carga de trabajo, plazos y alertas en modo consulta |

### 5.2 Portal público de postulantes

El portal permite:

- Consultar ofertas publicadas.
- Buscar ofertas por texto.
- Aplicar filtros disponibles.
- Consultar el detalle de cada vacante.
- Completar el formulario de postulación.
- Adjuntar CV en los formatos contemplados por el backend.
- Enviar la postulación sin iniciar sesión en el panel interno.
- Mostrar una respuesta de confirmación si el backend registra correctamente la operación.
- Preparar una cita mediante un enlace con información precargada en Google Calendar cuando ese flujo se utiliza.

El backend valida el archivo recibido. Los límites declarados son 5 MB por archivo y 6 MB para la solicitud multipart. La validación no depende únicamente de la extensión o del MIME declarado por el navegador.

### 5.3 Gestión de solicitudes, asignaciones y plazos

Las solicitudes relacionan un candidato con un proceso de evaluación. La implementación diferencia el responsable del proceso de la cuenta de Evaluador asignada.

- La asignación se valida en backend contra una cuenta activa con rol `EVALUADOR`.
- Las solicitudes históricas sin evaluador no reciben una asignación ficticia; quedan identificadas como pendientes de completar.
- La fecha límite es opcional.
- Las fechas se interpretan usando la zona horaria `America/Santiago`.

| Situación | Regla operativa |
|---|---|
| FINALIZADA | La solicitud se encuentra finalizada |
| ATRASADA | La fecha límite es anterior a la fecha local de Chile y la solicitud sigue abierta |
| PRÓXIMA A VENCER | La fecha límite está entre hoy y los próximos tres días |
| EN PLAZO | La fecha límite supera el umbral de los próximos tres días |
| SIN PLAZO DEFINIDO | La solicitud no tiene fecha límite |

La pantalla Gestión de plazos permite al Analista revisar solicitudes, modificar responsable, asignar Evaluador y mantener la fecha límite. Jefatura consulta estos datos, pero no realiza modificaciones.

### 5.4 Dashboard de Jefatura

El rol `JEFATURA` dispone de un espacio de consulta separado de las vistas operativas. Su objetivo es apoyar la supervisión del proceso sin otorgar permisos para editar candidatos, solicitudes, evaluaciones, resultados u observaciones.

**Indicadores principales**

- Postulaciones recibidas durante el período seleccionado.
- Solicitudes pendientes actuales.
- Entrevistas futuras registradas y no canceladas.
- Procesos en curso.
- Evaluaciones finalizadas que cuentan con resultado.

**Filtros**

- Últimos 7 días.
- Últimos 30 días.
- Últimos 90 días.
- Rango personalizado.
- Evaluador.
- Responsable.
- Estado de la solicitud.

**Vistas de gestión**

- Distribución de solicitudes por estado.
- Control de plazos: en plazo, próximas a vencer, atrasadas y sin plazo definido.
- Carga de trabajo agrupada por Evaluador.
- Seguimiento agrupado por responsable.
- Alertas de solicitudes que requieren atención.
- Tabla de seguimiento ordenable por estado, fecha de solicitud y fecha límite.

**Reglas de interpretación**

El período limita las postulaciones, evaluaciones finalizadas, distribución histórica y tabla principal. Los pendientes, procesos activos, carga de trabajo, alertas y situación de plazos reflejan la situación actual y no excluyen automáticamente solicitudes antiguas. Las entrevistas muestran citas futuras registradas y no dependen del período histórico seleccionado.

Las agrupaciones por Evaluador y responsable son independientes: el evaluador asignado no reemplaza el campo de responsable del proceso.

**Privacidad de la vista**

El endpoint de Jefatura entrega datos mínimos de seguimiento, por ejemplo, identificador de solicitud, nombre de candidato, cargo, responsable, Evaluador, estado y fechas. No debe utilizarse como vía de acceso a currículums, informes psicolaborales, correos, teléfonos ni observaciones privadas. El acceso al endpoint está restringido en backend al rol `JEFATURA`.

Documentación específica:

- [Informe de implementación del Dashboard de Jefatura](docs/Informe_Implementacion_Jefatura.md)
- [Manual de usuario del Dashboard de Jefatura](docs/Manual_Jefatura_AquaChile.md)

### 5.5 Tutorial guiado para especialistas

El panel contiene un recorrido contextual diseñado para orientar la operación de los perfiles `ANALISTA` y `EVALUADOR`.

- El contenido cambia según el rol autenticado.
- Se presenta cuando el usuario aún no registra el tutorial como completado.
- Explica navegación, módulos y responsabilidades del perfil.
- Permite avanzar y retroceder por los pasos del recorrido.
- Guarda la preferencia de finalización asociada al usuario en backend.
- Mantiene un respaldo local para conservar la experiencia ante una indisponibilidad temporal del backend.
- Permite volver a iniciar el recorrido desde la navegación lateral.

El rol `JEFATURA` no utiliza el tutorial operativo de Analista/Evaluador.

El contenido del recorrido está definido en `frontend-aquachile/src/constants/tutorialEspecialistas.js` y el componente en `frontend-aquachile/src/components/TutorialEspecialistas.jsx`.

Endpoints:

| Método | Endpoint | Descripción |
|---|---|---|
| GET | `/api/auth/tutorial` | Consultar preferencia del usuario autenticado |
| PUT | `/api/auth/tutorial` | Actualizar preferencia del usuario autenticado |

### 5.6 Análisis de CV e inteligencia artificial

El backend implementa un flujo de análisis asistido que contempla:

1. Extracción de texto desde archivos PDF compatibles.
2. Anonimización de información personal identificable antes de preparar la solicitud al proveedor.
3. Contraste de antecedentes con requisitos del cargo.
4. Organización de evidencias y resultados en estructuras procesables por la aplicación.
5. Registro del análisis preliminar.
6. Revisión y validación humana por parte de un Analista.
7. Consulta del análisis validado por perfiles internos autorizados.
8. Generación de preguntas de apoyo para entrevistas, cuando corresponde.

**Proveedores configurables**

- Google Gemini como proveedor principal.
- Groq como proveedor alternativo.

La disponibilidad depende de claves externas vigentes y de las condiciones de los proveedores.

**Límites de uso**

- El análisis es orientativo; no constituye una evaluación psicolaboral autónoma.
- No se implementa una decisión automática de contratación o descarte.
- La validación humana debe realizarse antes de utilizar el resultado como antecedente.
- La extracción automatizada documentada está enfocada en PDF con texto seleccionable; no se debe asumir reconocimiento OCR de documentos escaneados.
- Los resultados pueden contener errores, omisiones o sesgos y deben contrastarse con el CV y los criterios definidos.
- Todas las pruebas y demostraciones deben utilizar documentos ficticios.

---

## 6. Roles y permisos

La autorización se aplica en el backend. Ocultar una opción en React no sustituye la protección de los endpoints.

| Rol | Responsabilidades y alcance |
|---|---|
| `ANALISTA` | Gestionar ofertas, candidatos, postulaciones, documentos y requisitos; solicitar y validar análisis asistidos; crear solicitudes; asignar evaluadores y responsables; mantener plazos y citas; consultar el dashboard operativo |
| `EVALUADOR` | Consultar solicitudes y antecedentes autorizados; revisar análisis previamente validados; registrar evaluaciones y actualizar estados dentro de los permisos configurados |
| `JEFATURA` | Consultar indicadores, filtros, carga de trabajo y datos mínimos de seguimiento; no puede modificar solicitudes ni evaluaciones |
| Postulante público | Consultar ofertas publicadas y enviar una postulación desde el portal sin cuenta interna |

### 6.1 Aprovisionamiento de Jefatura

La cuenta `JEFATURA` no se crea mediante el registro público. Se provisiona desde variables del backend:

- `AQUACHILE_JEFATURA_USERNAME`
- `AQUACHILE_JEFATURA_NAME`
- `AQUACHILE_JEFATURA_EMAIL`
- `AQUACHILE_JEFATURA_PASSWORD`

Las cuatro variables deben estar configuradas simultáneamente. El correo debe utilizar el dominio `@aquachile.cl`. La contraseña se almacena mediante BCrypt.

El login no ofrece un selector de rol: el backend determina el perfil a partir de la cuenta autenticada. El registro interno exige el código de invitación configurado para habilitar roles internos; no debe permitirse la autoasignación libre de roles privilegiados.

---

## 7. Modelo de datos y almacenamiento

El backend utiliza entidades JPA relacionadas. Las entidades centrales del dominio son:

| Entidad | Responsabilidad |
|---|---|
| `Usuario` | Cuenta interna, rol, credenciales protegidas y preferencias |
| `OfertaLaboral` | Vacante, cargo, descripción, requisitos, ubicación, modalidad, cupos y publicación |
| `Candidato` | Datos de identificación y contacto, cargo de interés y antecedentes del proceso |
| `Postulacion` | Relación entre candidato y oferta; fecha y estado |
| `DocumentoPostulacion` | CV y metadatos vinculados a una postulación |
| `DocumentoCandidato` | Documento asociado al registro interno del candidato |
| `SolicitudEvaluacion` | Solicitud psicolaboral, estado, responsable, Evaluador y fecha límite |
| `Evaluacion` | Resultado asociado a una solicitud |
| `RequisitoCargo` | Criterios y requisitos utilizados para el análisis |
| `AnalisisCv` | Resultado del análisis asistido y antecedentes de validación |

### 7.1 Campos relevantes para seguimiento

La evolución de Jefatura y Gestión de plazos contempla:

- `evaluador_asignado` en solicitudes de evaluación.
- `fecha_limite` en solicitudes de evaluación.
- `estado_cita` en candidatos.
- `tutorial_especialistas_completado` en usuarios.

La migración SQL alternativa está en:

`database/migrations/20261213_dashboard_jefatura.sql`

La configuración habitual usa `spring.jpa.hibernate.ddl-auto=update`, por lo que Hibernate actualiza el esquema al iniciar. La migración manual se incluye como alternativa para entornos que administren el esquema con validación o migraciones controladas. No ejecutar una migración manual sin revisar previamente el estado del esquema.

### 7.2 Almacenamiento de CV

Los documentos se vinculan a una postulación o candidato y utilizan identificadores y metadatos que permiten localizar y validar el archivo. El flujo de postulaciones contempla un identificador UUID y un nombre lógico de contenedor. El repositorio conserva contenido documental en la base de datos y contempla una ruta física configurable mediante `AQUACHILE_STORAGE_DIR`.

El límite configurado para un CV individual es de 5 MB. Se admiten PDF, DOC y DOCX cuando el contenido corresponde a un archivo válido. Las descargas y consultas internas se realizan mediante endpoints protegidos.

**Alcance de almacenamiento:** el directorio físico es almacenamiento de archivos de la aplicación. No equivale por sí mismo a un gestor documental corporativo, a un bucket cloud con políticas empresariales ni a una solución completa de retención, auditoría y recuperación. Para Railway se debe montar un volumen persistente en `/app/storage-cv` o en la ruta configurada.

### 7.3 Persistencia MySQL local

`proyectoAquachile/docker-compose.yml` define:

- Imagen `mysql:8.0`.
- Contenedor `aquachile-mysql`.
- Puerto local `3306`.
- Base inicial `aquachile_db`.
- Volumen Docker `aquachile_mysql_data` montado en `/var/lib/mysql`.

El volumen conserva datos entre reinicios normales del contenedor; no sustituye un plan de respaldo y recuperación.

---

## 8. API REST y documentación OpenAPI

La API utiliza el prefijo `/api`. La especificación OpenAPI se genera desde el backend y puede consultarse cuando la aplicación está iniciada.

### 8.1 Grupos principales de recursos

| Recurso | Prefijo | Propósito |
|---|---|---|
| Autenticación | `/api/auth` | Login, logout, sesión, CSRF, registro y tutorial |
| Candidatos | `/api/candidatos` | Registro y consulta de candidatos; estado de citas |
| Ofertas | `/api/ofertas` | Administración interna de ofertas |
| Ofertas públicas | `/api/ofertas/publicas` | Consulta pública de vacantes publicadas |
| Postulaciones | `/api/postulaciones` | Registro y consulta de postulaciones |
| Documentos | `/api/documentos` | Documentos, CV y análisis |
| Solicitudes | `/api/solicitudes` | Creación, consulta, asignación y plazos |
| Evaluaciones | `/api/evaluaciones` | Registro y consulta de evaluaciones |
| Requisitos de cargo | `/api/requisitos-cargo` | Criterios y plantillas de requisitos |
| Usuarios | `/api/usuarios` | Consulta de evaluadores habilitados |
| Dashboard de Jefatura | `/api/jefatura` | Indicadores y seguimiento de consulta |

### 8.2 Operaciones representativas

| Método | Endpoint | Finalidad y acceso |
|---|---|---|
| GET | `/api/auth/csrf` | Obtener token CSRF |
| POST | `/api/auth/login` | Iniciar sesión |
| GET | `/api/auth/me` | Consultar sesión autenticada |
| POST | `/api/auth/logout` | Cerrar sesión |
| GET | `/api/auth/tutorial` | Consultar preferencia del tutorial para roles habilitados |
| PUT | `/api/auth/tutorial` | Actualizar preferencia del tutorial |
| GET | `/api/ofertas/publicas` | Listar ofertas publicadas |
| GET | `/api/ofertas/publicas/{id}` | Consultar detalle público |
| POST | `/api/postulaciones/publicas` | Registrar postulación pública con archivo |
| POST | `/api/solicitudes` | Crear solicitud de evaluación |
| PUT | `/api/solicitudes/{id}/asignacion` | Actualizar responsable y Evaluador; ANALISTA |
| PUT | `/api/solicitudes/{id}/plazo` | Actualizar fecha límite; ANALISTA |
| PUT | `/api/candidatos/{id}/cita/estado` | Actualizar estado de cita; ANALISTA |
| GET | `/api/jefatura/dashboard` | Consultar indicadores; JEFATURA |

La tabla es orientativa y no sustituye el contrato OpenAPI. Swagger documenta los parámetros, modelos, validaciones y respuestas disponibles en la versión ejecutada.

### 8.3 Filtros del dashboard

`GET /api/jefatura/dashboard` admite los siguientes filtros opcionales:

| Parámetro | Formato | Descripción |
|---|---|---|
| `desde` | Fecha ISO `yyyy-MM-dd` | Inicio del período |
| `hasta` | Fecha ISO `yyyy-MM-dd` | Fin del período |
| `evaluador` | Texto | Username del evaluador o `SIN_ASIGNAR` |
| `responsable` | Texto | Responsable o `SIN_RESPONSABLE` |
| `estado` | Texto | Estado de la solicitud |

El backend valida el rango y aplica la autorización del rol `JEFATURA`.

### 8.4 Códigos HTTP habituales

| Código | Significado |
|---|---|
| `200` | Consulta u operación exitosa |
| `201` | Recurso creado |
| `204` | Operación exitosa sin cuerpo |
| `400` | Datos, parámetros o archivo inválidos |
| `401` | Sesión ausente o credenciales inválidas |
| `403` | Rol insuficiente o protección CSRF no satisfecha |
| `404` | Recurso inexistente o no disponible |
| `409` | Conflicto de negocio, por ejemplo duplicidad |
| `413` | Solicitud o archivo superior al límite permitido |

### 8.5 Autenticación y CSRF

La autenticación utiliza JWT transportado en cookie HttpOnly. Las operaciones de escritura protegidas requieren token CSRF mediante el encabezado `X-CSRF-TOKEN`. Las rutas públicas expresamente habilitadas no requieren sesión interna para consultar ofertas o registrar postulaciones.

Swagger permite explorar el contrato; no sustituye pruebas de permisos, validaciones ni seguridad.

---

## 9. Despliegue: Vercel y Railway

El repositorio incorpora configuración para desplegar los dos frontends en Vercel y el backend en Railway. La presencia de estos archivos acredita que existe configuración de despliegue, pero no demuestra por sí sola que todos los servicios estén actualmente disponibles, correctamente configurados o validados para producción.

### 9.1 Arquitectura de despliegue

| Componente | Plataforma prevista | Directorio raíz |
|---|---|---|
| Panel interno | Vercel | `frontend-aquachile/` |
| Portal público | Vercel | `portal-postulantes-aquachile/` |
| API REST Spring Boot | Railway | `proyectoAquachile/` |
| MySQL de despliegue | Railway u otro servicio MySQL privado | Servicio de base de datos |
| Documentos CV | Volumen persistente privado | `/app/storage-cv` |

El backend utiliza el dominio configurado en ambos `vercel.json`:

`https://proyecto-aquachile-production.up.railway.app`

Este es el destino configurado para las reescrituras `/api`. No se incluyen dominios públicos de los dos proyectos Vercel porque no están declarados como valores fijos en el repositorio.

### 9.2 Vercel — Panel interno

Archivo de configuración:

`frontend-aquachile/vercel.json`

Configuración relevante:

- Reescribe `/api/:path*` hacia el backend Railway.
- Reescribe el resto de las rutas hacia `/index.html` para soportar navegación de una SPA.
- El proyecto utiliza Vite y genera la carpeta `dist`.

Configuración de proyecto sugerida en Vercel:

| Ajuste | Valor |
|---|---|
| Framework preset | Vite |
| Root Directory | `frontend-aquachile` |
| Install Command | `npm ci` |
| Build Command | `npm run build` |
| Output Directory | `dist` |
| Variable | `VITE_API_BASE_URL=/api` |

`VITE_API_BASE_URL=/api` es importante para el despliegue: el cliente Axios usa `http://localhost:8080/api` como valor alternativo si la variable no está definida. Sin esta variable, una compilación desplegada podría intentar acceder al backend local del navegador en lugar de utilizar la reescritura de Vercel.

### 9.3 Vercel — Portal público

Archivo de configuración:

`portal-postulantes-aquachile/vercel.json`

Configuración de proyecto sugerida:

| Ajuste | Valor |
|---|---|
| Framework preset | Vite |
| Root Directory | `portal-postulantes-aquachile` |
| Install Command | `npm ci` |
| Build Command | `npm run build` |
| Output Directory | `dist` |
| Variable | `VITE_API_BASE_URL=/api` |

El archivo `vercel.json` contiene las reescrituras hacia Railway y el fallback de rutas SPA. El portal también utiliza `VITE_API_BASE_URL` y, si no se define, recurre a la dirección local de desarrollo.

### 9.4 Railway — Backend Spring Boot

El backend contiene un `Dockerfile` multi-stage:

- Etapa de construcción basada en JDK 21.
- Descarga de dependencias mediante Maven Wrapper.
- Compilación del artefacto JAR.
- Etapa de ejecución basada en JRE 21.
- Usuario del contenedor sin privilegios de root.
- Puerto de escucha configurable mediante `PORT`.
- Directorio documental configurable mediante `AQUACHILE_STORAGE_DIR`.

Configuración de servicio sugerida en Railway:

| Ajuste | Valor |
|---|---|
| Root Directory | `proyectoAquachile` |
| Builder | Dockerfile |
| Dockerfile | `proyectoAquachile/Dockerfile` (relativo al repositorio) |
| Start command | El definido en el Dockerfile |
| Profile | `SPRING_PROFILES_ACTIVE=prod` |
| Puerto | Variable dinámica `PORT` de Railway |
| Health check | `/actuator/health` |

El `Dockerfile` ejecuta `./mvnw clean package -DskipTests` al construir la imagen. Por tanto, la construcción de la imagen no ejecuta la suite de pruebas ni reemplaza el comando `./mvnw clean verify` que debe ejecutarse antes de desplegar.

### 9.5 Railway — Base de datos MySQL

El backend acepta variables estándar `DB_*` y alternativas habituales `MYSQL*`. Se debe conectar la aplicación a la base de datos del entorno y utilizar credenciales privadas.

No se deben copiar credenciales de desarrollo del `docker-compose.yml` a Railway. La base productiva debe disponer de usuario de privilegios mínimos, acceso privado y política de respaldo.

### 9.6 Railway — Volumen persistente para CV

La configuración de producción utiliza por defecto:

`/app/storage-cv`

Si el backend guarda archivos en el sistema de archivos, se debe crear y montar un volumen persistente privado en esa ruta, o definir `AQUACHILE_STORAGE_DIR` con una ruta persistente equivalente.

El volumen no sustituye los respaldos de MySQL: los documentos almacenados en base de datos y los archivos conservados en disco deben incluirse en el plan de recuperación según el mecanismo usado por cada registro.

### 9.7 Variables de entorno del despliegue

Como mínimo, revisar y configurar de forma segura:

- `SPRING_PROFILES_ACTIVE=prod`
- `PORT` (inyectada por Railway)
- Credenciales privadas de MySQL.
- `JWT_SECRET` aleatorio y privado.
- `JWT_COOKIE_SECURE=true` cuando se utiliza HTTPS.
- `AQUACHILE_CORS_ALLOWED_ORIGINS` con los orígenes exactos permitidos.
- `AQUACHILE_STORAGE_DIR=/app/storage-cv` si se utiliza esa ruta.
- Credenciales iniciales de Analista y Evaluador.
- Las cuatro variables `AQUACHILE_JEFATURA_*` si se provisionará esa cuenta.
- `BREVO_API_KEY` y `MAIL_FROM_EMAIL` cuando se utilice Brevo.
- `GEMINI_API_KEY` y, si corresponde, `GROQ_API_KEY`.

Los secretos deben cargarse en la sección de variables del entorno correspondiente, nunca escribirse en `vercel.json`, Dockerfile, README o archivos versionados.

### 9.8 CORS y dominios

El backend configura CORS a partir de `AQUACHILE_CORS_ALLOWED_ORIGINS` o `CORS_ALLOWED_ORIGINS`. Para producción deben declararse los orígenes exactos de las aplicaciones Vercel que consumen la API.

No se debe usar `*` junto con credenciales. Cuando se utilicen dominios de Preview, deben añadirse solo si forman parte del flujo de validación y están autorizados.

### 9.9 Comprobaciones posteriores al despliegue

Una vez configuradas las plataformas, verificar:

1. Que el backend responda correctamente en `/actuator/health`.
2. Que Swagger UI y el documento OpenAPI carguen según la política de acceso definida.
3. Que ambos frontends carguen sin errores de compilación.
4. Que `VITE_API_BASE_URL=/api` esté presente en las compilaciones Vercel.
5. Que las reescrituras `/api` lleguen al backend Railway.
6. Que CORS, cookies, CSRF y autenticación funcionen desde los dominios reales.
7. Que la persistencia de MySQL sobreviva a un reinicio controlado.
8. Que el volumen de documentos permanezca montado tras un redeploy.
9. Que el envío de correo se pruebe con destinatarios autorizados.
10. Que los proveedores de IA respondan con claves de prueba.
11. Que no se expongan datos ficticios o técnicos en logs públicos.
12. Que el procedimiento de respaldo y restauración esté documentado y probado en una base separada.

**Disponibilidad:** los nombres de dominio y las reescrituras se toman de la configuración versionada. La disponibilidad actual de Vercel, Railway, MySQL, correo, IA y volúmenes debe confirmarse en los paneles de cada proveedor. Esta documentación no declara una validación productiva que no esté acreditada en el repositorio.

---

## 10. Instalación y ejecución local

### 10.1 Requisitos previos

- Git.
- JDK 21.
- Node.js y npm compatibles con Vite 8.
- Docker Desktop en Windows/macOS, o Docker Engine y Docker Compose en Linux.
- PowerShell en Windows o terminal Bash en Linux.

### 10.2 Clonar el repositorio

La rama principal es `main`.

```bash
git clone https://github.com/Lunalker/Proyecto-Aquachile.git
cd Proyecto-Aquachile
```

### 10.3 Iniciar MySQL con Docker Compose

Desde la raíz:

```bash
cd proyectoAquachile
docker compose up -d
docker compose ps
```

MySQL queda expuesto localmente en `localhost:3306`. Docker Compose crea la base `aquachile_db` y el volumen `aquachile_mysql_data`.

El `docker-compose.yml` actual utiliza credenciales de desarrollo. No deben utilizarse en un servicio público.

Comandos de operación:

```bash
docker compose stop
docker compose start
docker compose down
```

`docker compose down` elimina el contenedor, pero conserva el volumen nombrado salvo que se solicite expresamente su eliminación. No ejecutar `docker compose down -v` si se necesita conservar la base.

### 10.4 Configurar e iniciar el backend

Abrir una nueva terminal en `proyectoAquachile`.

**Windows PowerShell**

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "root"
$env:AQUACHILE_ANALISTA_PASSWORD = "CambiarClaveLocalAnalista"
$env:AQUACHILE_EVALUADOR_PASSWORD = "CambiarClaveLocalEvaluador"
$env:JWT_SECRET = "SECRETO_LOCAL_ALEATORIO_DE_AL_MENOS_32_BYTES"
$env:JWT_COOKIE_SECURE = "false"

.\mvnw.cmd spring-boot:run
```

**Linux**

```bash
export DB_USERNAME="root"
export DB_PASSWORD="root"
export AQUACHILE_ANALISTA_PASSWORD="CambiarClaveLocalAnalista"
export AQUACHILE_EVALUADOR_PASSWORD="CambiarClaveLocalEvaluador"
export JWT_SECRET="SECRETO_LOCAL_ALEATORIO_DE_AL_MENOS_32_BYTES"
export JWT_COOKIE_SECURE="false"

./mvnw spring-boot:run
```

Los valores son ejemplos locales; se deben reemplazar por valores propios. El secreto JWT debe ser aleatorio y privado. `JWT_COOKIE_SECURE=false` solo corresponde a pruebas locales sobre HTTP. En HTTPS debe usarse `true`.

Cuando Spring Boot termine de iniciar, la API estará disponible en `http://localhost:8080/api`.

### 10.5 Instalar e iniciar el panel interno

Desde otra terminal, en la raíz:

```bash
cd frontend-aquachile
npm ci
npm run dev -- --port 5173
```

Panel interno:

`http://localhost:5173`

### 10.6 Instalar e iniciar el portal público

Desde otra terminal, en la raíz:

```bash
cd portal-postulantes-aquachile
npm ci
npm run dev -- --port 5174
```

Portal público:

`http://localhost:5174`

El portal público y el panel interno aceptan `VITE_API_BASE_URL`. En local pueden utilizar el valor predeterminado `http://localhost:8080/api`. En Vercel se recomienda establecerlo como `/api` para aprovechar las reescrituras declaradas en `vercel.json`.

### 10.7 Verificar documentación y salud

Con el backend iniciado:

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Health check: `http://localhost:8080/actuator/health`

### 10.8 Detener servicios

Para detener MySQL sin eliminar el volumen:

```bash
cd proyectoAquachile
docker compose stop
```

Los procesos de Spring Boot, Vite y el portal público se detienen desde las terminales donde fueron iniciados. También existen scripts generales de operación en la raíz, descritos en la sección 15.

---

## 11. Configuración mediante variables de entorno

Spring Boot importa opcionalmente un archivo `.env` desde la carpeta del backend o desde la raíz. También lee variables del sistema. Un `.env` con credenciales reales nunca debe subirse al repositorio.

### 11.1 Servidor y base de datos

| Variable | Uso |
|---|---|
| `PORT` | Puerto HTTP del backend; 8080 por defecto |
| `DB_HOST` / `MYSQLHOST` | Host MySQL |
| `DB_PORT` / `MYSQLPORT` | Puerto MySQL |
| `DB_NAME` / `MYSQLDATABASE` | Nombre de base de datos |
| `DB_USERNAME` / `MYSQLUSER` | Usuario MySQL |
| `DB_PASSWORD` / `MYSQLPASSWORD` | Contraseña MySQL |
| `DB_USE_SSL` | Parámetro SSL de la URL JDBC |

Cuando se definen ambas familias, la configuración prioriza `DB_*` frente a sus alternativas `MYSQL*`. En local, la base configurada por defecto es `aquachile_db`.

### 11.2 Autenticación y cuentas internas

| Variable | Uso |
|---|---|
| `AQUACHILE_ANALISTA_PASSWORD` | Contraseña inicial de la cuenta Analista |
| `AQUACHILE_EVALUADOR_PASSWORD` | Contraseña inicial de la cuenta Evaluador |
| `JWT_SECRET` | Secreto de firma JWT HS256; mínimo 32 bytes |
| `JWT_ISSUER` | Emisor del token; `aquachile-api` por defecto |
| `JWT_TTL_MINUTES` | Vigencia del token en minutos; 20 por defecto |
| `JWT_COOKIE_SECURE` | Marca Secure de la cookie JWT; true en HTTPS |
| `AQUACHILE_INVITE_CODE` | Código requerido para habilitar registro interno controlado |
| `AQUACHILE_JEFATURA_USERNAME` | Usuario de la cuenta Jefatura |
| `AQUACHILE_JEFATURA_NAME` | Nombre visible de Jefatura |
| `AQUACHILE_JEFATURA_EMAIL` | Correo corporativo de Jefatura; debe terminar en `@aquachile.cl` |
| `AQUACHILE_JEFATURA_PASSWORD` | Contraseña inicial de Jefatura |

La cuenta Jefatura se aprovisiona solamente cuando las cuatro variables `AQUACHILE_JEFATURA_*` están configuradas simultáneamente. Las cuentas ya creadas no necesariamente se actualizan al cambiar una variable de contraseña; los cambios deben realizarse mediante el procedimiento de administración correspondiente.

### 11.3 CORS y almacenamiento

| Variable | Uso |
|---|---|
| `AQUACHILE_CORS_ALLOWED_ORIGINS` | Orígenes permitidos, separados por coma |
| `CORS_ALLOWED_ORIGINS` | Nombre alternativo para los orígenes |
| `AQUACHILE_STORAGE_DIR` | Directorio físico de CV; `storage-cv` por defecto |

Para Vercel, declarar los dominios reales de las aplicaciones. En Railway, montar volumen persistente sobre la ruta elegida.

### 11.4 Datos ficticios de demostración

| Variable | Uso |
|---|---|
| `AQUACHILE_DEMO_DATA_ENABLED` | Habilita carga opcional de datos ficticios cuando vale `true` |
| `AQUACHILE_DEMO_EVALUADOR_2_PASSWORD` | Contraseña para una segunda cuenta Evaluador ficticia |

La carga de demostración está desactivada por defecto. El inicializador solo agrega datos cuando no encuentra candidatos, postulaciones ni solicitudes. No utilizarlo para mezclar datos ficticios con una base que contenga registros que se necesiten conservar.

### 11.5 Inteligencia artificial

| Variable | Uso |
|---|---|
| `GEMINI_API_KEY` | Clave del proveedor principal Google Gemini |
| `GROQ_API_KEY` | Clave del proveedor alternativo Groq |

Sin claves vigentes, los flujos que requieren llamadas externas de IA no pueden completar el análisis real.

### 11.6 Correo electrónico

| Variable | Uso |
|---|---|
| `MAIL_PROVIDER` | `smtp` para desarrollo local o `brevo` para API HTTPS |
| `MAIL_HOST` | Host SMTP; `smtp.gmail.com` por defecto |
| `MAIL_PORT` | Puerto SMTP; 587 por defecto |
| `MAIL_USERNAME` | Cuenta de envío SMTP |
| `MAIL_PASSWORD` | Contraseña SMTP o clave de aplicación |
| `BREVO_API_KEY` | Clave de API de Brevo |
| `BREVO_API_URL` | Endpoint HTTPS de Brevo; por defecto `https://api.brevo.com/v3/smtp/email` |
| `MAIL_FROM_EMAIL` | Correo remitente; requerido por Brevo |
| `MAIL_FROM_NAME` | Nombre visible del remitente |

La configuración de producción usa Brevo por defecto. El repositorio no contiene integración con Resend.

### 11.7 Frontend

| Variable | Uso |
|---|---|
| `VITE_API_BASE_URL` | URL base para las peticiones HTTP |

En desarrollo local, puede omitirse para utilizar `http://localhost:8080/api`. Para Vercel, configurar `/api` en cada proyecto Vercel, dado que ambos archivos `vercel.json` redirigen ese prefijo al backend Railway.

### 11.8 Perfil de producción

El archivo de producción se encuentra en:

`proyectoAquachile/src/main/resources/application-prod.properties`

Se activa con:

```text
SPRING_PROFILES_ACTIVE=prod
```

El perfil contempla:

- Conexión MySQL mediante variables de Railway.
- Persistencia Hibernate con `ddl-auto=update`.
- Ruta documental configurable.
- CORS por lista explícita de orígenes.
- Cookie segura para HTTPS.
- Proveedor Brevo por defecto.
- Respuestas de error sin trazas ni detalles internos.
- Health check sin detalles sensibles.

El validador de configuración de producción revisa secretos y credenciales críticas. No se debe asumir que una aplicación está preparada para exposición pública solo por activar el perfil; se deben configurar y verificar todas las variables requeridas.

---

## 12. Cuentas y datos de demostración

En una base local nueva, el inicializador puede crear cuentas de desarrollo para ANALISTA y EVALUADOR si no existen. Las contraseñas se obtienen de `AQUACHILE_ANALISTA_PASSWORD` y `AQUACHILE_EVALUADOR_PASSWORD`; los valores de respaldo definidos en propiedades son exclusivos de desarrollo local.

La cuenta JEFATURA se crea cuando las cuatro variables `AQUACHILE_JEFATURA_*` son válidas y están presentes.

El inicializador `InicializadorDemoJefatura` es optativo. Para activarlo:

```bash
AQUACHILE_DEMO_DATA_ENABLED=true
```

Para crear un segundo Evaluador ficticio, se puede definir `AQUACHILE_DEMO_EVALUADOR_2_PASSWORD`.

La carga solo se ejecuta cuando no existen candidatos, postulaciones ni solicitudes. Está destinada a poblar un entorno vacío con datos ficticios para observar los indicadores de gestión. No debe ejecutarse sobre una base que contenga registros que se necesiten preservar.

---

## 13. Pruebas automatizadas y cobertura

La solución contiene pruebas automatizadas para el panel interno y backend. El portal público no declara actualmente una suite automatizada propia.

### 13.1 Estado de cobertura documentado

| Módulo | Cobertura de líneas | Evidencia |
|---|---:|---|
| Panel interno React | **85,73 %** | Reporte Vitest versionado en `frontend-aquachile/coverage/` |
| Backend Spring Boot | **≥85 % informado por el equipo** | Regla JaCoCo configurada y ejecución local `clean verify` informada; adjuntar reporte HTML generado para auditoría |
| Portal público React | No medida con suite propia | No existe suite automatizada independiente en este módulo |

**Cobertura del panel interno:** el reporte versionado indica 1.490 líneas cubiertas de 1.738 líneas instrumentadas. Las otras métricas del reporte son 81,61 % de statements, 69,73 % de branches y 80,27 % de functions. El porcentaje requerido por la EFT se expresa como cobertura de líneas.

**Cobertura del backend:** `pom.xml` configura JaCoCo con un mínimo de 85 % de líneas a nivel `BUNDLE`. El equipo informa haber ejecutado `clean verify` con cumplimiento del umbral. El HTML JaCoCo no se encuentra dentro del ZIP recibido ni versionado en `main`; para una revisión reproducible, ejecutar nuevamente el comando y conservar `target/site/jacoco/index.html` junto con el resultado de Maven.

El umbral se aplica a las clases incluidas en JaCoCo. La configuración excluye `Model`, `Dto`, `Config` y la clase principal `*Application.class`. El porcentaje debe interpretarse considerando estas exclusiones.

### 13.2 Inventario de tests

En la versión revisada del ZIP hay:

| Módulo | Archivos de prueba | Herramientas |
|---|---:|---|
| Panel interno React | 18 | Vitest, React Testing Library, jest-dom y user-event |
| Backend Spring Boot | 27 | JUnit, Spring Boot Test y Mockito |
| Portal público React | 0 | Sin suite propia en esta versión |

En los 27 archivos Java del ZIP se contabilizan 84 anotaciones `@Test`. La cantidad de archivos o métodos no demuestra por sí sola la calidad de las aserciones ni el cumplimiento de cobertura; debe revisarse junto con los reportes.

### 13.3 Ejecutar pruebas del panel interno

Desde `frontend-aquachile/`:

```bash
npm ci
npm run test:run
```

Modo interactivo:

```bash
npm run test
```

Generar cobertura:

```bash
npm run test:coverage
```

Reporte HTML:

```text
frontend-aquachile/coverage/index.html
```

### 13.4 Ejecutar pruebas del backend

Desde `proyectoAquachile/`:

**Windows PowerShell**

```powershell
.\mvnw.cmd clean verify
```

**Linux**

```bash
./mvnw clean verify
```

`clean verify` limpia resultados anteriores, compila, ejecuta pruebas, genera el reporte JaCoCo y aplica el control de cobertura de líneas del 85 %. Si la cobertura no alcanza el límite, Maven debe finalizar con `BUILD FAILURE` en la fase de verificación.

Para ejecutar solo los tests sin aplicar la regla final de `verify`:

```powershell
.\mvnw.cmd test
```

o en Linux:

```bash
./mvnw test
```

Reporte HTML:

```text
proyectoAquachile/target/site/jacoco/index.html
```

El reporte se genera localmente y no se incluye en el repositorio por defecto.

La configuración de pruebas utiliza H2 en memoria con modo de compatibilidad MySQL. Esto facilita la ejecución reproducible de la suite y aísla los datos de test de la base local; no reemplaza una prueba adicional contra MySQL 8 para verificar diferencias específicas del motor real.

### 13.5 Áreas cubiertas por pruebas

**Panel interno**

- Autenticación y persistencia de sesión.
- Rutas protegidas y navegación por rol.
- Dashboard operativo y Dashboard de Jefatura.
- Tutoriales y contenido diferenciado.
- Calendario y estado de citas.
- Registro y validación de candidatos.
- Gestión de ofertas.
- Documentos de candidatos.
- Gestión de plazos.
- Solicitudes y evaluaciones.
- Menú de notificaciones y utilidades.

**Backend**

- Configuración de producción.
- Contrato OpenAPI y disponibilidad de Swagger.
- Asignación de responsable y Evaluador.
- Login, registro, verificación y controles de autenticación.
- JWT, cookies, CSRF y autorización por rol.
- Publicación y administración de ofertas.
- Postulaciones y seguridad de archivos CV.
- Preferencias del tutorial.
- Dashboard de Jefatura y cálculo de indicadores.
- Anonimización de información personal.
- Extracción PDF y validación de archivos.
- Orquestación de análisis asistido.
- Cliente Gemini nativo, selección de modelos, errores y reintentos.
- Cliente Groq y resiliencia de proveedores.
- Servicios de correo y reglas de negocio.

### 13.6 Portal público

El portal público no tiene una suite automatizada independiente en esta versión. Se recomienda incorporar pruebas para:

- Búsqueda y filtrado de ofertas.
- Consulta del detalle de vacantes.
- Validaciones de campos obligatorios.
- Validación de archivos y límites de tamaño.
- Envío multipart de la postulación.
- Manejo de respuestas HTTP y errores de la API.
- Confirmación de registro exitoso.

### 13.7 Compilación y lint

Panel interno:

```bash
cd frontend-aquachile
npm ci
npm run lint
npm run build
```

Portal público:

```bash
cd portal-postulantes-aquachile
npm ci
npm run lint
npm run build
```

Backend:

```bash
cd proyectoAquachile
./mvnw clean verify
```

En Windows se usa `.\mvnw.cmd` en lugar de `./mvnw`.

### 13.8 Evidencia sugerida para la entrega

Para que una persona evaluadora pueda reproducir los resultados, conservar:

- Fecha y commit evaluado.
- Resultado final de `npm run test:coverage`.
- Carpeta de cobertura frontend o un ZIP que contenga su `index.html`.
- Resultado de `.\mvnw.cmd clean verify` o `./mvnw clean verify`.
- Carpeta `target/site/jacoco/` generada por JaCoCo.
- Registro de pruebas ejecutadas, fallidas y omitidas.
- Evidencia separada de pruebas funcionales de correo, agenda y servicios externos.

---

## 14. Compilación y empaquetado

### 14.1 Panel interno

Desde `frontend-aquachile/`:

```bash
npm ci
npm run build
```

La salida se genera en `dist/`.

### 14.2 Portal público

Desde `portal-postulantes-aquachile/`:

```bash
npm ci
npm run build
```

La salida se genera en `dist/`.

### 14.3 Backend

Desde `proyectoAquachile/`:

Windows:

```powershell
.\mvnw.cmd package
```

Linux:

```bash
./mvnw package
```

El artefacto JAR se genera bajo `target/`.

Para verificar cobertura y ejecutar las pruebas, utilizar `clean verify`, no solamente `package`.

### 14.4 Imagen Docker

El `Dockerfile` del backend utiliza una etapa de construcción basada en JDK 21 y una etapa de ejecución basada en JRE 21. La imagen final utiliza un usuario sin privilegios de root y expone el puerto dinámico configurado mediante `PORT`.

La etapa de empaquetado ejecuta Maven con `-DskipTests`. La construcción de la imagen no acredita el resultado de la suite ni la cobertura JaCoCo. La validación debe ejecutarse antes por medio de los comandos de pruebas descritos en la sección 13.

---

## 15. Scripts de operación local

En la raíz existen scripts para iniciar y detener los servicios principales.

### Windows

Iniciar:

```powershell
& ".\iniciar-todo(Windows).bat"
```

Detener los procesos y pausar MySQL:

```powershell
& ".\detener-todo(Windows).bat"
```

### Linux

Preparar permisos e iniciar:

```bash
chmod +x iniciar-todo-Linux.sh detener-todo-Linux.sh
./iniciar-todo-Linux.sh
```

Detener:

```bash
./detener-todo-Linux.sh
```

Los scripts coordinan MySQL, Spring Boot, panel y portal. El comportamiento depende de las dependencias y puertos locales. Los registros se guardan en `logs/` cuando la carpeta se crea durante el arranque.

Para depurar un servicio, conviene iniciarlo por separado siguiendo la sección 10.

---

## 16. Seguridad, privacidad y uso responsable

La aplicación incluye controles técnicos relevantes, pero su presencia no equivale a una certificación de seguridad ni a una autorización para procesar información personal real.

### 16.1 Controles observados en el código

- JWT firmado con HS256 y transportado en cookie HttpOnly.
- Cookie con `SameSite=Lax` y atributo `Secure` configurable.
- Protección CSRF para operaciones de escritura.
- Contraseñas almacenadas mediante BCrypt.
- Autorización por rol en rutas y controladores.
- Separación entre operaciones públicas e internas.
- Validación de formato, tamaño y contenido de los archivos CV en backend.
- Endpoints protegidos para consulta y descarga documental.
- Anonimización de información identificable antes de enviar texto a proveedores IA.
- Dashboard de Jefatura con respuesta de datos mínimos y acceso restringido.
- Validación de configuración crítica para el perfil de producción.
- Respuestas de error de producción sin trazas ni detalles internos.

### 16.2 Consideraciones para una evaluación corporativa

Antes de utilizar el prototipo con información real se requiere, como mínimo:

1. Definir propósito, base jurídica y responsables de cada tratamiento de datos.
2. Determinar políticas de retención, eliminación y acceso a documentos.
3. Establecer auditoría de consultas, descargas y modificaciones.
4. Revisar la transferencia de información a proveedores externos de IA.
5. Evaluar el riesgo de reidentificación del contenido anonimizado.
6. Definir permisos de almacenamiento, respaldos y recuperación.
7. Verificar TLS, secretos gestionados y cuentas de privilegios mínimos.
8. Revisar logs, errores y correos para evitar exposición de datos.
9. Separar ambientes de desarrollo, pruebas y producción.
10. Someter la solución a revisión formal de seguridad, privacidad y continuidad operativa.

### 16.3 Uso responsable de IA

La IA apoya la organización y el análisis preliminar de antecedentes. No debe sustituir el juicio profesional, emitir un diagnóstico ni decidir por sí sola la continuidad o descarte de una persona postulante. Los resultados deben ser interpretados por personas autorizadas, contrastados con evidencias y documentados bajo criterios definidos por el equipo responsable.

### 16.4 Integraciones y privacidad

Los documentos de postulación y los análisis pueden contener información personal sensible. No enviar CV reales a proveedores de IA ni a servicios externos durante la demostración académica. Las claves de API deben mantenerse fuera del repositorio y las cuentas de prueba deben estar autorizadas.

---

## 17. Respaldo y recuperación de MySQL

Se incluyen scripts para respaldo lógico y restauración:

- `scripts/backup-mysql.sh`
- `scripts/restore-mysql.sh`

### 17.1 Generar respaldo

Los scripts aceptan variables `DB_*` o `MYSQL*`. Ejemplo en Bash:

```bash
export MYSQLHOST="host_mysql"
export MYSQLPORT="3306"
export MYSQLDATABASE="aquachile_db"
export MYSQLUSER="usuario"
export MYSQLPASSWORD="clave"

./scripts/backup-mysql.sh
```

El respaldo se guarda en `./backups/` como archivo comprimido `.sql.gz`. Puede cambiarse el directorio usando `BACKUP_DIR`.

Se requieren las herramientas `mysqldump` y `gzip`.

### 17.2 Restaurar respaldo

```bash
./scripts/restore-mysql.sh ./backups/archivo.sql.gz
```

El script solicita escribir exactamente `RESTAURAR_BASE_DATOS` antes de ejecutar la restauración.

**Advertencia:** la restauración modifica la base destino. Validar el archivo, servidor y nombre de base antes de confirmar. Probar primero sobre una base aislada. No restaurar sobre información productiva sin autorización y un respaldo previo.

Los scripts cubren la base de datos. Si la instalación utiliza una copia física de documentos, respaldar también el volumen de `storage-cv` y verificar la correspondencia entre archivos y registros.

---

## 18. Estructura del repositorio

```text
Proyecto-Aquachile/
├── frontend-aquachile/                    # Panel interno React
│   ├── src/
│   │   ├── components/                    # Componentes compartidos y tutorial
│   │   ├── constants/                     # Catálogos y pasos del tutorial
│   │   ├── context/                       # Contexto de autenticación
│   │   ├── pages/                         # Dashboards, ofertas, candidatos y procesos
│   │   ├── services/                      # Comunicación con la API
│   │   └── utils/                         # Validaciones y utilidades
│   ├── coverage/                          # Reporte de cobertura versionado
│   ├── vercel.json                        # Rewrites a Railway y fallback SPA
│   ├── package.json
│   └── package-lock.json
│
├── portal-postulantes-aquachile/          # Portal público React
│   ├── src/
│   │   ├── componet/                      # Componentes del portal
│   │   ├── services/                      # Comunicación con la API
│   │   └── utils/                         # Utilidades del portal
│   ├── vercel.json                        # Rewrites a Railway y fallback SPA
│   ├── package.json
│   └── package-lock.json
│
├── proyectoAquachile/                     # Backend Spring Boot
│   ├── src/main/java/.../
│   │   ├── Config/                        # Inicializadores y OpenAPI
│   │   ├── Controller/                    # Endpoints REST
│   │   ├── Dto/                           # Objetos de transferencia
│   │   ├── Model/                         # Entidades JPA
│   │   ├── Repository/                    # Persistencia
│   │   ├── Security/                      # JWT y autorización
│   │   └── Service/                       # Negocio, correo, IA y documentos
│   ├── src/main/resources/                # Configuración Spring
│   ├── src/test/                          # Pruebas y configuración de test
│   ├── Dockerfile
│   ├── docker-compose.yml                 # MySQL local y volumen
│   ├── pom.xml
│   └── mvnw / mvnw.cmd
│
├── database/
│   └── migrations/                        # Migración SQL alternativa
├── docs/
│   ├── Informe_Implementacion_Jefatura.md
│   └── Manual_Jefatura_AquaChile.md
├── scripts/
│   ├── backup-mysql.sh
│   └── restore-mysql.sh
├── Capturas del proyecto/                 # Evidencias visuales disponibles
├── iniciar-todo(Windows).bat
├── iniciar-todo-Linux.sh
├── detener-todo(Windows).bat
├── detener-todo-Linux.sh
└── README.md
```

La estructura resume carpetas y archivos principales; omite dependencias instaladas, archivos compilados y recursos estáticos auxiliares.

---

## 19. Documentación complementaria y evidencias

| Recurso | Descripción |
|---|---|
| [Informe técnico de Jefatura](docs/Informe_Implementacion_Jefatura.md) | Implementación, permisos, indicadores, reglas de negocio, endpoints y pruebas del dashboard |
| [Manual del Dashboard de Jefatura](docs/Manual_Jefatura_AquaChile.md) | Acceso, indicadores, filtros, carga de trabajo, plazos y privacidad |
| [Capturas del proyecto](Capturas%20del%20proyecto/) | Evidencias visuales disponibles |
| [Capturas de pruebas](Capturas%20del%20proyecto/Test/) | Evidencias visuales de pruebas de interfaz |
| [Panel interno](frontend-aquachile/) | Código del panel privado |
| [Portal público](portal-postulantes-aquachile/) | Código del portal de postulantes |
| [Backend](proyectoAquachile/) | API, seguridad, persistencia y servicios |

Para una entrega formal se recomienda agregar un manual general de usuario con capturas reales tomadas desde una instancia ejecutándose, el reporte JaCoCo generado y evidencias de las integraciones externas.

---

## 20. Resolución de problemas frecuentes

| Problema | Causa probable | Revisión |
|---|---|---|
| Backend no conecta con MySQL | Contenedor detenido, host o credenciales incorrectas | Revisar `docker compose ps` y variables DB/MYSQL |
| Puerto 3306, 8080, 5173 o 5174 ocupado | Otro proceso utiliza el puerto | Detener el proceso o cambiar la configuración coherentemente |
| La sesión no se mantiene en local | Cookie Secure activada sobre HTTP o configuración CORS | Revisar `JWT_COOKIE_SECURE=false` solo en desarrollo HTTP y los orígenes permitidos |
| Operación de escritura responde 403 | Token CSRF ausente o rol insuficiente | Revisar `X-CSRF-TOKEN`, cookie CSRF y rol |
| Jefatura recibe 403 | La cuenta no tiene el rol `JEFATURA` | Revisar aprovisionamiento de la cuenta y permisos |
| Dashboard no carga | Backend o MySQL no disponibles; filtros inválidos | Revisar health check, logs y parámetros |
| Vercel intenta llamar a localhost | `VITE_API_BASE_URL` no definida en build | Configurar `VITE_API_BASE_URL=/api` y volver a desplegar |
| Vercel recibe error de API/CORS | Rewrite o dominio no autorizado | Verificar `vercel.json`, Railway y `AQUACHILE_CORS_ALLOWED_ORIGINS` |
| Railway no inicia | Perfil o variables requeridas incompletas | Revisar logs, `SPRING_PROFILES_ACTIVE=prod` y variables MySQL/JWT |
| CV no se conserva tras redeploy | Volumen ausente o ruta incorrecta | Revisar montaje y `AQUACHILE_STORAGE_DIR` |
| No se envían correos | Proveedor o credenciales incompletas | Revisar `MAIL_PROVIDER`, SMTP o `BREVO_API_KEY` y `MAIL_FROM_EMAIL` |
| El análisis IA falla | Clave ausente, cuota, proveedor o PDF incompatible | Revisar claves Gemini/Groq y formato del documento |
| Maven `verify` falla por cobertura | JaCoCo no alcanza el 85 % configurado | Abrir `target/site/jacoco/index.html` y revisar clases no cubiertas |
| No hay reporte JaCoCo | Se ejecutó `package` o `test` incorrectamente, o no se completó la fase | Ejecutar `clean verify` y revisar `target/site/jacoco/` |

---

## 21. Mantenimiento y evolución

Para mantener una base reproducible y facilitar la continuidad del proyecto se recomienda:

- Mantener `package-lock.json` y Maven Wrapper versionados.
- Utilizar `npm ci` para instalaciones reproducibles.
- Ejecutar lint, pruebas y build de cada frontend antes de integrar cambios.
- Ejecutar `mvnw clean verify` antes de aceptar cambios de backend.
- Incorporar pruebas automatizadas para el portal público.
- Mantener reportes de cobertura correspondientes al commit evaluado.
- Versionar cambios de esquema y validar migraciones en una base de prueba.
- Revisar dependencias y vulnerabilidades de Java, Node y librerías.
- Mantener entornos separados para desarrollo, pruebas y despliegue.
- Conservar respaldos y probar la restauración de MySQL y documentos.
- Actualizar README y manuales cuando cambien roles, endpoints, variables o flujos.
- No versionar `node_modules/`, `target/`, `.env` ni secretos.

### Convención de commits recomendada

- `feat(jefatura): incorpora indicadores de seguimiento`
- `fix(auth): corrige validación de permisos`
- `test(backend): amplía pruebas de asignación`
- `test(frontend): agrega cobertura de filtros`
- `docs(readme): actualiza guía de despliegue`

---

## 22. Estado de cumplimiento y brechas frente a la EFT

La siguiente matriz distingue capacidades presentes en el código de los requisitos que necesitan integración o evidencia adicional. No equivale a una certificación de cumplimiento.

| Requisito / área | Estado observado | Observación para revisión |
|---|---|---|
| Interfaz React y experiencia responsive | Implementado | Panel interno y portal público |
| Portal público y consulta de ofertas | Implementado | Consulta sin sesión interna |
| Registro de postulaciones | Implementado | Formulario y validación en backend |
| CV y documentos | Implementado con alcance de prototipo | Persistencia documental, identificadores y endpoints protegidos; no es un gestor documental corporativo |
| JWT y permisos por rol | Implementado | Cookie HttpOnly, CSRF y reglas por rol; requiere evaluación de seguridad formal |
| Flujo de solicitudes | Implementado | Estados, responsables, evaluadores y plazos |
| Dashboard de Jefatura | Implementado | Indicadores y seguimiento de consulta |
| Tutorial para especialistas | Implementado | Recorridos por rol para Analista y Evaluador |
| API REST y Swagger/OpenAPI | Implementado | Contrato disponible con backend activo |
| IA responsable | Implementado con alcance acotado | Gemini/Groq configurables, anonimización y revisión humana |
| Correo transaccional | Parcial respecto de la EFT | SMTP y Brevo están contemplados; Resend no está integrado |
| Google Calendar | Parcial respecto de la EFT | Se genera un enlace prellenado; no se crea un evento mediante Google Calendar API desde backend |
| Google Meet | No implementado como integración automática | No se genera ni registra enlace Meet vía API |
| Microsoft Entra ID | No implementado | La autenticación actual utiliza cuentas locales y JWT |
| Cobertura de líneas del panel interno | Reporte disponible sobre el 85 % | 85,73 % en el reporte Vitest versionado |
| Cobertura de líneas del backend | Cumplimiento ≥85 % informado por el equipo | JaCoCo aplica el umbral; adjuntar el reporte generado para auditoría |
| Pruebas del portal público | Pendiente | El módulo no declara suite automatizada propia |
| Vercel y Railway | Configuración presente | `vercel.json`, Dockerfile y perfil Railway; validar disponibilidad y variables del entorno |
| Almacenamiento cloud privado corporativo | No implementado como servicio corporativo | Requiere servicio administrado, políticas de acceso, retención y respaldo |
| Integración corporativa real | Fuera del alcance académico | Requiere autorización, arquitectura y acceso corporativo |

### 22.1 Integraciones: distinción técnica

**Correo electrónico**

`EmailService` contempla envío por SMTP y por API HTTPS de Brevo. El código no integra Resend. Por tanto, no se debe presentar como una integración Resend aunque cumpla el propósito general de notificación por correo en el entorno configurado.

**Google Calendar y Meet**

Los componentes `AgendarCitaCalendar` y las utilidades `generarEnlaceGoogleCalendar` preparan una URL oficial de Google Calendar con título, fecha, horario, duración, detalles, ubicación y correo invitado. El usuario abre el enlace y confirma el evento en Calendar. No se identificó una llamada backend a Google Calendar API, persistencia de ID externo de evento ni generación automática de enlace Meet. El estado de cita almacenado en la aplicación no sustituye la sincronización completa con Google.

**Microsoft Entra ID**

La autenticación actual utiliza cuentas almacenadas por la aplicación y JWT. No se incluye federación OAuth/OIDC con el directorio corporativo.

**Vercel y Railway**

Los archivos del repositorio configuran el despliegue de los frontends Vite en Vercel y del backend Spring Boot mediante Docker en Railway. La configuración requiere variables correctas, volumen persistente, CORS, secretos y verificación posterior al despliegue.

### 22.2 Evolución técnica recomendada

1. Incorporar Resend o acordar formalmente el proveedor de correo requerido por la contraparte.
2. Desarrollar integración server-to-server con Google Calendar API, creación, actualización y cancelación de eventos.
3. Incorporar generación de Meet mediante las capacidades autorizadas de Google Workspace.
4. Persistir una entidad de reserva con identificador externo, participantes, zona horaria, estado y URL de reunión.
5. Evaluar integración corporativa con Microsoft Entra ID en entorno autorizado.
6. Agregar suite de pruebas automatizadas para el portal público.
7. Conservar los reportes de cobertura frontend y backend asociados al commit final.
8. Evaluar almacenamiento de documentos privado y administrado, con retención, auditoría y recuperación.
9. Completar manual de usuario general con capturas reales.
10. Realizar una revisión formal de seguridad, privacidad, continuidad y tratamiento de datos antes de cualquier piloto productivo.

---

## 23. Referencias del proyecto

- **Repositorio:** https://github.com/Lunalker/Proyecto-Aquachile
- **Rama principal:** https://github.com/Lunalker/Proyecto-Aquachile/tree/main
- **Backend Railway configurado en los rewrites Vercel:** https://proyecto-aquachile-production.up.railway.app
- **Swagger esperado:** https://proyecto-aquachile-production.up.railway.app/swagger-ui.html
- **Health check esperado:** https://proyecto-aquachile-production.up.railway.app/actuator/health

Las URLs de Railway se derivan de la configuración del proyecto. Su disponibilidad y estado operativo deben verificarse en la plataforma al momento de la demostración.

---

## 24. Nota final para revisión de AquaChile

Este MVP permite revisar una propuesta funcional de centralización del proceso de postulación y evaluación psicolaboral, con separación de roles, trazabilidad de solicitudes, resguardo documental, apoyo de IA bajo revisión humana y un espacio de consulta para Jefatura.

La configuración de Vercel y Railway aporta una ruta de despliegue para los tres componentes, pero no convierte el prototipo en una solución productiva validada. La transición a un entorno corporativo requiere cerrar las brechas identificadas, formalizar integraciones externas, validar seguridad y privacidad, fortalecer el almacenamiento documental, acreditar pruebas y cobertura sobre el commit entregado y obtener la autorización de las áreas responsables de AquaChile.

**AquaChile · Proyecto académico de Vinculación con el Medio · Desarrollo Full Stack II · Duoc UC · 2026**
