# AquaChile — Plataforma de Reclutamiento y Evaluación Psicolaboral

MVP académico Full Stack desarrollado para apoyar el proceso de reclutamiento, postulación y evaluación psicolaboral. El proyecto integra un panel interno para el equipo de reclutamiento y evaluación, un portal público de oportunidades laborales y una API REST conectada a MySQL.

> **Contexto y uso:** proyecto académico de Desarrollo Full Stack II (DSY1104), Duoc UC, 2026. No es una plataforma corporativa oficial de AquaChile. Para demostraciones y pruebas se deben utilizar exclusivamente datos ficticios y documentos de prueba. No cargar currículums reales ni información personal sensible.

---

## Tabla de contenidos

- [Objetivo y alcance](#objetivo-y-alcance)
- [Arquitectura](#arquitectura)
- [Tecnologías](#tecnologías)
- [Funcionalidades](#funcionalidades)
- [Roles y permisos](#roles-y-permisos)
- [Modelo de datos y almacenamiento](#modelo-de-datos-y-almacenamiento)
- [API REST y Swagger](#api-rest-y-swagger)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Requisitos previos](#requisitos-previos)
- [Instalación y ejecución local](#instalación-y-ejecución-local)
- [Configuración mediante variables de entorno](#configuración-mediante-variables-de-entorno)
- [Cuentas de demostración y datos iniciales](#cuentas-de-demostración-y-datos-iniciales)
- [Pruebas y cobertura](#pruebas-y-cobertura)
- [Compilación de los proyectos](#compilación-de-los-proyectos)
- [Seguridad y consideraciones de despliegue](#seguridad-y-consideraciones-de-despliegue)
- [Scripts de inicio y detención](#scripts-de-inicio-y-detención)
- [Evidencias y documentación complementaria](#evidencias-y-documentación-complementaria)
- [Estado y limitaciones conocidas](#estado-y-limitaciones-conocidas)

---

## Objetivo y alcance

La plataforma busca centralizar información y actividades del proceso de selección y evaluación psicolaboral. Permite administrar vacantes, recibir postulaciones desde un portal público, almacenar los currículums asociados, revisar antecedentes con apoyo de inteligencia artificial y gestionar solicitudes y evaluaciones internas.

El flujo general del sistema es el siguiente:

1. El Analista crea una oferta laboral y la publica.
2. La oferta publicada queda disponible en el portal público.
3. El postulante consulta la vacante, completa el formulario y adjunta su CV.
4. El backend registra al candidato y la postulación, y almacena el documento asociado.
5. El Analista revisa la postulación y puede solicitar un análisis asistido por IA cuando el documento es compatible.
6. El Analista revisa y valida manualmente el análisis antes de que pueda ser utilizado como antecedente por el Evaluador.
7. El Analista crea una solicitud de evaluación y asigna un profesional responsable.
8. El Evaluador consulta las solicitudes, registra el resultado de la evaluación y actualiza el estado correspondiente.

El proyecto contempla además calendario de citas, notificaciones en el panel y generación de preguntas de apoyo para entrevistas a partir de análisis previamente validados.

## Arquitectura

La solución utiliza una arquitectura de backend monolítico con Spring Boot y dos aplicaciones independientes desarrolladas en React:

- **Panel interno:** aplicación para Analistas y profesionales Evaluadores.
- **Portal público de postulantes:** aplicación independiente para consultar vacantes y enviar postulaciones sin iniciar sesión.
- **API REST:** concentra las reglas de negocio, autenticación, autorización, validaciones y persistencia.
- **MySQL 8:** almacena las entidades del proceso, los metadatos y el contenido binario de documentos.
- **Servicios externos opcionales:** proveedores de IA y servidor SMTP para correo electrónico.

```mermaid
flowchart TD
    A[Panel interno React<br/>localhost:5173]
    P[Portal público React<br/>localhost:5174]
    API[API REST Spring Boot<br/>localhost:8080]
    DB[(MySQL 8<br/>Docker Compose)]
    GEM[Google Gemini]
    GROQ[Groq - proveedor alternativo]
    MAIL[Servidor SMTP - opcional]

    A --> API
    P --> API
    API --> DB
    API --> GEM
    API -. alternativa si está configurada .-> GROQ
    API -. correo si está configurado .-> MAIL
```

### Direcciones locales predeterminadas

| Componente | Dirección |
|---|---|
| Panel interno | `http://localhost:5173` |
| Portal público | `http://localhost:5174` |
| API REST | `http://localhost:8080/api` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| Especificación OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| MySQL | `localhost:3306` |

Las direcciones anteriores corresponden al entorno local. En otro entorno deben reemplazarse por los dominios y puertos configurados para ese despliegue.

## Tecnologías

| Componente | Tecnologías principales |
|---|---|
| Panel interno | React 19, Vite 8, JavaScript, React Router 7, Axios y Tailwind CSS 4 |
| Portal público | React 19, Vite 8, JavaScript y Axios |
| Backend | Java 21, Spring Boot 4.1.1, Spring Web MVC, Spring Security y Spring Data JPA |
| Autenticación | JWT HS256 en cookie HttpOnly, autorización por roles y protección CSRF |
| Base de datos | MySQL 8 y Docker Compose |
| Documentación API | OpenAPI 3, Springdoc y Swagger UI |
| Procesamiento documental | Apache PDFBox |
| Inteligencia artificial | Google Gemini como proveedor principal y Groq como alternativa configurable |
| Correo | Spring Boot Mail y SMTP configurable |
| Pruebas frontend | Vitest, React Testing Library, jest-dom y user-event |
| Pruebas backend | JUnit y Spring Boot Test |
| Cobertura | Vitest Coverage V8 y JaCoCo |

Las versiones exactas de las dependencias se encuentran en los archivos `package.json`, `package-lock.json` y `pom.xml` de cada módulo.

## Funcionalidades

### Panel interno

| Módulo | Descripción |
|---|---|
| Inicio de sesión | Autenticación de usuarios internos y consulta de la sesión activa. |
| Dashboard | Vista general e indicadores de gestión. Incluye listado de candidatos y resumen de solicitudes. |
| Gestión de ofertas | Crear, consultar, editar, publicar y despublicar ofertas laborales. |
| Candidatos | Registrar, consultar y actualizar antecedentes de candidatos. |
| Postulaciones | Consultar postulaciones recibidas y su relación con la oferta y el candidato. |
| Documentos | Consultar, adjuntar, reemplazar y descargar documentos asociados a candidatos y postulaciones, según permisos. |
| Análisis de CV | Ejecutar análisis asistido por IA, consultar resultados y registrar revisión humana. |
| Requisitos de cargo | Consultar y administrar criterios utilizados para contrastar los antecedentes del CV. |
| Solicitudes | Crear solicitudes de evaluación, relacionarlas con candidatos y postulaciones y asignar responsables. |
| Evaluaciones | Consultar solicitudes, registrar resultados y actualizar estados. |
| Calendario | Consultar y gestionar la planificación de citas desde el panel. |
| Notificaciones | Consultar avisos disponibles en la interfaz interna. |

### Portal público de postulantes

El portal es independiente del panel interno y no requiere autenticación para consultar vacantes o enviar una postulación.

Incluye:

- Listado de ofertas publicadas.
- Búsqueda por texto.
- Filtros por categoría y modalidad.
- Consulta del detalle de una oferta.
- Formulario público de postulación.
- Adjuntar CV en formato PDF, DOC o DOCX, con un límite de 5 MB.
- Validación de los datos y del archivo antes de enviar la postulación.
- Selección opcional de fecha y bloque horario de cita.
- Mensaje de confirmación al registrar correctamente la postulación.

Las ofertas despublicadas o inexistentes no deben poder consultarse desde el detalle público ni recibir nuevas postulaciones.

### Análisis de CV mediante IA

El backend incorpora un flujo de análisis asistido que contempla:

1. Extracción de texto desde documentos PDF compatibles.
2. Anonimización de información personal identificable antes de construir la solicitud al proveedor de IA.
3. Comparación de antecedentes del CV con requisitos asociados al cargo.
4. Verificación de evidencias y construcción de un resultado estructurado.
5. Registro del resultado preliminar.
6. Revisión y validación humana por parte de un Analista.
7. Consulta del análisis validado y generación de preguntas de apoyo para el proceso de entrevista.

**La IA es una herramienta de apoyo.** No toma decisiones automáticas de contratación o descarte. Los resultados deben ser revisados por una persona responsable y no reemplazan una evaluación profesional.

La disponibilidad del análisis depende de configurar una clave válida para el proveedor de IA. La configuración contempla Gemini como proveedor principal y Groq como alternativa cuando se configura su clave. El análisis automatizado está habilitado para PDF auténticos con texto seleccionable; los archivos DOC y DOCX pueden almacenarse, pero deben revisarse manualmente para este flujo.

## Roles y permisos

El backend reconoce dos roles internos:

| Rol | Responsabilidades principales |
|---|---|
| **ANALISTA** | Administrar ofertas y candidatos; consultar postulaciones y documentos; crear solicitudes; ejecutar y validar análisis de CV; administrar requisitos de cargo; consultar el dashboard y gestionar cuentas internas autorizadas. |
| **EVALUADOR** | Consultar solicitudes y antecedentes autorizados; consultar análisis de CV previamente validados; registrar evaluaciones y actualizar estados de las solicitudes según los permisos configurados. |
| **JEFATURA** | Consultar exclusivamente indicadores agregados, carga por evaluador/responsable y plazos mediante el Dashboard de Jefatura. No puede modificar solicitudes ni evaluaciones. |

El portal público no requiere una cuenta interna. La autorización se aplica en el backend; ocultar una opción en la interfaz no sustituye la protección de los endpoints.

## Modelo de datos y almacenamiento

El backend utiliza entidades JPA relacionadas. Entre las principales se encuentran:

| Entidad | Responsabilidad |
|---|---|
| `Candidato` | Datos de identificación, contacto y antecedentes del postulante. |
| `OfertaLaboral` | Cargo, categoría, ubicación, modalidad, fecha de publicación, cupos, descripción, funciones, requisitos y beneficios. |
| `Postulacion` | Vincula un candidato con una oferta, registra la fecha y el estado de la postulación y mantiene identificadores lógicos de almacenamiento. |
| `DocumentoPostulacion` | Conserva el CV de una postulación y sus metadatos. |
| `DocumentoCandidato` | Conserva un documento CV asociado directamente al registro interno del candidato. |
| `SolicitudEvaluacion` | Relaciona un candidato y, opcionalmente, una postulación con un profesional responsable y un estado de evaluación. |
| `Evaluacion` | Registra el resultado asociado a una solicitud. |
| `RequisitoCargo` | Mantiene criterios que pueden utilizarse en la evaluación de antecedentes. |
| `AnalisisCv` | Conserva el resultado del análisis asistido por IA y los datos de su revisión humana. |
| `Usuario` | Cuentas internas, roles y estado de habilitación. |

### Relaciones principales

- Una oferta laboral puede recibir múltiples postulaciones.
- Un candidato puede registrar múltiples postulaciones.
- Cada postulación se vincula con una oferta y un candidato.
- El documento CV de una postulación se relaciona uno a uno con esa postulación.
- El documento CV interno se relaciona con un candidato.
- Una solicitud de evaluación se relaciona con un candidato y puede asociarse a una postulación.
- Una evaluación se vincula a una solicitud.
- Un análisis puede asociarse a un documento de candidato o a un documento de postulación.

### Almacenamiento de CV

Los CV asociados a postulaciones se almacenan en MySQL como contenido binario en la entidad `DocumentoPostulacion` (columna `LONGBLOB`), junto con metadatos como nombre original, tipo MIME, tamaño, fecha de carga y hash SHA-256. Los documentos cargados desde el panel para un candidato se almacenan en la entidad `DocumentoCandidato`, también como contenido binario.

El flujo de postulaciones asigna un UUID y un nombre lógico de contenedor. Además, el servicio intenta escribir una copia física del documento bajo el directorio local `storage-cv/`. La persistencia principal del archivo se encuentra en MySQL; la copia física es un respaldo local de la implementación y no corresponde a un bucket cloud.

Se validan extensiones, tamaño y firmas binarias reales de los formatos admitidos. El límite configurado para el CV es de 5 MB. El acceso a la consulta y descarga del documento se realiza a través de endpoints internos protegidos.

## API REST y Swagger

La API utiliza el prefijo `/api`. La documentación interactiva está disponible cuando el backend está iniciado:

- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

Swagger agrupa las operaciones por módulo y documenta los mecanismos de autenticación y protección CSRF. Para operaciones protegidas, el cliente debe conservar la cookie JWT y enviar el encabezado CSRF requerido en las solicitudes de escritura.

### Grupos principales de endpoints

| Recurso | Prefijo | Operaciones principales |
|---|---|---|
| Autenticación | `/api/auth` | Obtener CSRF, iniciar/cerrar sesión, consultar sesión, registrar y verificar cuentas; administración interna de cuentas y roles. |
| Candidatos | `/api/candidatos` | Listar, consultar, crear y actualizar candidatos. |
| Ofertas laborales | `/api/ofertas` | Consultar ofertas, crear, actualizar, publicar y despublicar. |
| Ofertas públicas | `/api/ofertas/publicas` | Listar vacantes publicadas y consultar su detalle sin autenticación. |
| Postulaciones | `/api/postulaciones` | Recibir postulaciones públicas, consultar postulaciones y obtener metadatos o archivos CV. |
| Documentos | `/api/documentos` | Consultar, adjuntar, reemplazar, descargar o eliminar CV de candidatos; obtener fichas PDF y consultar flujos de análisis. |
| Solicitudes | `/api/solicitudes` | Crear y consultar solicitudes y actualizar sus estados. |
| Evaluaciones | `/api/evaluaciones` | Consultar y registrar evaluaciones psicolaborales. |
| Requisitos de cargo | `/api/requisitos-cargo` | Consultar, crear, cargar plantillas y desactivar requisitos. |
| Usuarios | `/api/usuarios` | Consultar evaluadores activos disponibles para asignación. |

La tabla es una orientación por recurso. Para revisar rutas, parámetros, modelos, respuestas, códigos HTTP y permisos exactos, utilizar Swagger UI o la especificación OpenAPI generada por el backend.

### Operaciones representativas

| Método | Ruta | Acceso / propósito |
|---|---|---|
| `GET` | `/api/auth/csrf` | Público; obtiene token CSRF. |
| `POST` | `/api/auth/login` | Público; inicia sesión y emite cookie JWT. |
| `GET` | `/api/auth/me` | Autenticado; consulta sesión activa. |
| `POST` | `/api/auth/logout` | Autenticado; cierra sesión e invalida el token. |
| `GET` | `/api/ofertas/publicas` | Público; lista ofertas publicadas. |
| `GET` | `/api/ofertas/publicas/{id}` | Público; consulta el detalle de una oferta publicada. |
| `POST` | `/api/postulaciones/publicas` | Público; recibe una postulación multipart con CV. |
| `GET` | `/api/candidatos` | ANALISTA; lista candidatos. |
| `POST` | `/api/candidatos` | ANALISTA; registra candidato. |
| `GET` | `/api/postulaciones` | ANALISTA o EVALUADOR; lista postulaciones. |
| `POST` | `/api/solicitudes` | ANALISTA; crea solicitud de evaluación. |
| `POST` | `/api/evaluaciones` | EVALUADOR; registra evaluación. |

### Códigos HTTP relevantes

- **200 OK:** consulta o actualización exitosa.
- **201 Created:** recurso creado correctamente, por ejemplo una postulación pública.
- **204 No Content:** operación exitosa o consulta sin cuerpo de respuesta.
- **400 Bad Request:** datos o archivo inválidos.
- **401 Unauthorized:** falta autenticación válida o las credenciales no son correctas.
- **403 Forbidden:** rol insuficiente o token CSRF inválido.
- **404 Not Found:** recurso inexistente o no disponible públicamente.
- **409 Conflict:** conflicto, por ejemplo una postulación duplicada.
- **413 Payload Too Large:** archivo superior al límite permitido.

## Estructura del repositorio

```text
Proyecto-Aquachile/
├── frontend-aquachile/                  # Panel interno React
│   ├── src/
│   │   ├── components/                  # Componentes compartidos
│   │   ├── context/                     # Contexto de autenticación
│   │   ├── pages/                       # Vistas del panel
│   │   │   └── test/                    # Pruebas de interfaz
│   │   ├── services/                    # Comunicación HTTP con la API
│   │   └── utils/                       # Validaciones y funciones auxiliares
│   ├── coverage/                        # Reporte de cobertura frontend versionado
│   ├── package.json
│   └── package-lock.json
│
├── portal-postulantes-aquachile/        # Portal público React
│   ├── src/
│   │   ├── componet/                    # Componentes del portal
│   │   ├── services/                    # Comunicación HTTP con la API
│   │   └── utils/                       # Utilidades del portal
│   ├── package.json
│   └── package-lock.json
│
├── proyectoAquachile/                   # Backend Spring Boot
│   ├── src/main/java/com/example/proyectoAquachile/
│   │   ├── Config/                      # Inicialización y OpenAPI
│   │   ├── Controller/                  # Endpoints REST
│   │   ├── Dto/                         # Objetos de transferencia
│   │   ├── Model/                       # Entidades JPA
│   │   ├── Repository/                  # Persistencia
│   │   ├── Security/                    # JWT y autorización
│   │   └── Service/                     # Lógica de negocio e IA
│   ├── src/main/resources/              # Configuración de Spring
│   ├── src/test/                        # Pruebas backend
│   ├── docker-compose.yml               # MySQL 8
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── Capturas del proyecto/               # Evidencias visuales y pruebas
├── iniciar-todo(Windows).bat            # Arranque conjunto en Windows
├── iniciar-todo-Linux.sh                 # Arranque conjunto en Linux
├── detener-todo(Windows).bat             # Detención en Windows
├── detener-todo-Linux.sh                 # Detención en Linux
└── README.md
```

## Requisitos previos

Instalar y tener disponibles:

- **Git**, para clonar el repositorio.
- **JDK 21**, requerido por el backend.
- **Node.js y npm**, en versiones compatibles con Vite 8.
- **Docker Desktop** (Windows/macOS) o Docker Engine y Docker Compose (Linux).
- **PowerShell** en Windows o una terminal Bash en Linux.

Puertos utilizados por defecto:

| Puerto | Servicio |
|---|---|
| 3306 | MySQL |
| 8080 | Backend Spring Boot |
| 5173 | Panel interno Vite |
| 5174 | Portal público Vite |

Si alguno está ocupado, debe liberarse o actualizarse de forma coherente en la configuración del proyecto.

## Instalación y ejecución local

### 1. Clonar el repositorio

La rama predeterminada del repositorio es `main`:

```bash
git clone https://github.com/Lunalker/Proyecto-Aquachile.git
cd Proyecto-Aquachile
```

### 2. Iniciar MySQL con Docker Compose

Desde la raíz del repositorio:

```bash
cd proyectoAquachile
docker compose up -d
docker compose ps
```

El archivo `docker-compose.yml` utiliza la imagen `mysql:8.0`, expone el puerto `3306` y define `root` como contraseña de desarrollo. También configura la creación inicial de la base `aquachile_db`.

> **Nota de configuración:** el datasource de Spring está configurado por defecto para conectarse a una base llamada `aquachile` y utiliza `createDatabaseIfNotExist=true`, mientras que Docker Compose inicializa `aquachile_db`. Por ello, pueden existir ambas bases en el mismo servidor MySQL. Antes de preparar otro entorno, se recomienda alinear ambos nombres y revisar el usuario y permisos de conexión.

> **Persistencia:** el `docker-compose.yml` actual no declara explícitamente un volumen con nombre para `/var/lib/mysql`. Para una instancia permanente o una demostración que deba conservar datos al recrear servicios, configura un volumen persistente administrado y realiza respaldos antes de modificar o eliminar contenedores.

### 3. Configurar e iniciar el backend

Abrir una terminal nueva dentro de `proyectoAquachile`.

**Windows PowerShell:**

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "root"
$env:AQUACHILE_ANALISTA_PASSWORD = "CambiarClaveAnalistaLocal"
$env:AQUACHILE_EVALUADOR_PASSWORD = "CambiarClaveEvaluadorLocal"
$env:JWT_SECRET = "CambiarPorUnaClaveLocalDeAlMenos32Bytes"
$env:JWT_COOKIE_SECURE = "false"

.\mvnw.cmd spring-boot:run
```

**Linux:**

```bash
export DB_USERNAME="root"
export DB_PASSWORD="root"
export AQUACHILE_ANALISTA_PASSWORD="CambiarClaveAnalistaLocal"
export AQUACHILE_EVALUADOR_PASSWORD="CambiarClaveEvaluadorLocal"
export JWT_SECRET="CambiarPorUnaClaveLocalDeAlMenos32Bytes"
export JWT_COOKIE_SECURE="false"

./mvnw spring-boot:run
```

Los valores son ejemplos para un entorno local. Reemplázalos por claves propias. Nunca utilices contraseñas de demostración ni secretos de desarrollo en un servidor público.

Cuando Spring Boot termine de iniciar, la API quedará disponible en `http://localhost:8080/api`.

### 4. Iniciar el panel interno

Abrir otra terminal desde la raíz del repositorio:

```bash
cd frontend-aquachile
npm ci
npm run dev -- --port 5173
```

Panel interno: `http://localhost:5173`.

### 5. Iniciar el portal público

Abrir una tercera terminal desde la raíz del repositorio:

```bash
cd portal-postulantes-aquachile
npm ci
npm run dev -- --port 5174
```

Portal público: `http://localhost:5174`.

El portal admite configurar la URL base de la API mediante `VITE_API_BASE_URL`. Si no se define, utiliza `http://localhost:8080/api`.

El servicio HTTP del panel interno utiliza actualmente `http://localhost:8080/api` como URL base fija en `frontend-aquachile/src/services/api.js`.

### 6. Verificar Swagger

Con el backend activo, abrir:

`http://localhost:8080/swagger-ui.html`

Desde Swagger se pueden revisar los grupos de endpoints y ejecutar operaciones compatibles con el esquema de seguridad del backend.

### 7. Detener los servicios

Para detener MySQL sin eliminar el contenedor:

```bash
cd proyectoAquachile
docker compose stop
```

Para volver a iniciar el contenedor ya creado:

```bash
docker compose start
```

También se pueden utilizar los scripts generales descritos en [Scripts de inicio y detención](#scripts-de-inicio-y-detención).

## Configuración mediante variables de entorno

Spring Boot lee la configuración desde variables de entorno y permite importar un archivo `.env` opcional desde la carpeta del backend o desde la raíz del repositorio. No se debe subir un archivo `.env` que contenga secretos al control de versiones.

| Variable | Uso | Valor local predeterminado |
|---|---|---|
| `DB_USERNAME` | Usuario MySQL | `root` |
| `DB_PASSWORD` | Contraseña MySQL | `root` |
| `AQUACHILE_ANALISTA_PASSWORD` | Contraseña inicial de la cuenta Analista | `admin123` |
| `AQUACHILE_EVALUADOR_PASSWORD` | Contraseña inicial de la cuenta Evaluador | `user123` |
| `JWT_SECRET` | Secreto de firma JWT HS256; mínimo 32 bytes | Secreto de desarrollo definido en `application.properties` |
| `JWT_ISSUER` | Emisor incluido en el JWT | `aquachile-api` |
| `JWT_TTL_MINUTES` | Duración del token en minutos | `20` |
| `JWT_COOKIE_SECURE` | Marca `Secure` de la cookie JWT; `true` para HTTPS | `false` |
| `AQUACHILE_INVITE_CODE` | Código opcional para registro interno controlado | Vacío |
| `GEMINI_API_KEY` | Clave del proveedor principal de IA | Vacío |
| `GROQ_API_KEY` | Clave del proveedor alternativo de IA | Vacío |
| `MAIL_HOST` | Servidor SMTP | `smtp.gmail.com` |
| `MAIL_PORT` | Puerto SMTP | `587` |
| `MAIL_USERNAME` | Usuario o cuenta SMTP | Vacío |
| `MAIL_PASSWORD` | Clave SMTP o contraseña de aplicación | Vacío |
| `VITE_API_BASE_URL` | URL de API para el portal público | `http://localhost:8080/api` |

### Consideraciones sobre variables

- `JWT_SECRET` debe tener al menos 32 bytes para firmar tokens HS256. Debe ser aleatorio, privado y diferente en cada entorno.
- `JWT_COOKIE_SECURE` debe permanecer en `false` solo para desarrollo local HTTP. En un despliegue HTTPS debe configurarse en `true`.
- Si no se configuran claves de IA, las funciones que dependen de proveedores externos no podrán completar llamadas reales.
- Las variables `MAIL_*` son necesarias únicamente para habilitar el envío de correo SMTP y los flujos que dependen de verificación por correo.
- `VITE_API_BASE_URL` se utiliza en el portal público. La URL del servicio HTTP del panel interno está fijada actualmente en su archivo de servicios.
- La lista de orígenes CORS permitidos está definida en `SecurityConfig.java` y contempla actualmente `http://localhost:5173` y `http://localhost:5174`. Para desplegar en otros dominios debe actualizarse esa configuración.

## Cuentas de demostración y datos iniciales

En el primer inicio del backend se crean dos cuentas internas si no existen previamente:

| Usuario | Rol | Variable que determina la contraseña |
|---|---|---|
| `analista` | `ANALISTA` | `AQUACHILE_ANALISTA_PASSWORD` |
| `evaluador` | `EVALUADOR` | `AQUACHILE_EVALUADOR_PASSWORD` |

Si no se definen esas variables, el código utiliza las contraseñas locales de respaldo `admin123` para `analista` y `user123` para `evaluador`. Son valores exclusivos de desarrollo local y no deben utilizarse en un entorno accesible públicamente.

También se cargan tres ofertas laborales ficticias cuando la tabla de ofertas está vacía. Son datos de demostración y pueden administrarse desde el panel interno.

Las cuentas creadas por el inicializador quedan almacenadas en MySQL. Si ya existen, el inicializador no las reemplaza automáticamente; para cambiar contraseñas se debe utilizar la configuración o el flujo administrativo correspondiente.

## Pruebas y cobertura

El repositorio contiene pruebas automatizadas para el panel administrativo y el backend. El portal público no incluye actualmente una suite automatizada propia.

### Resumen del inventario

| Módulo | Archivos de prueba | Herramientas |
|---|---:|---|
| Panel interno React | 10 | Vitest, React Testing Library, jest-dom y user-event |
| Backend Spring Boot | 22 | JUnit y Spring Boot Test |
| Portal público React | 0 | No dispone actualmente de suite propia |

El número anterior corresponde a archivos de prueba presentes en el repositorio; no equivale necesariamente al número de casos o aserciones ejecutados.

### Panel interno: ejecución

Desde la carpeta `frontend-aquachile`:

```bash
npm ci
npm run test:run
```

Para ejecutar Vitest en modo interactivo:

```bash
npm run test
```

Para generar un reporte de cobertura:

```bash
npm run test:coverage
```

El proyecto declara `@vitest/coverage-v8`. El reporte HTML se genera en:

```text
frontend-aquachile/coverage/index.html
```

En la copia del repositorio revisada, el reporte de cobertura frontend versionado muestra los siguientes valores:

| Métrica | Resultado del reporte |
|---|---:|
| Statements | 71,45 % |
| Branches | 57,66 % |
| Functions | 64,16 % |
| Lines | 76,17 % |

La cobertura de líneas del reporte disponible es inferior al objetivo académico del 85 %. Los valores pueden cambiar al volver a ejecutar las pruebas después de modificar el código. Para una cifra actualizada, generar nuevamente el reporte con `npm run test:coverage`.

### Backend: ejecución

Las pruebas backend se encuentran en `proyectoAquachile/src/test/java`.

**Windows PowerShell:**

```powershell
cd proyectoAquachile
.\mvnw.cmd test
```

**Linux:**

```bash
cd proyectoAquachile
./mvnw test
```

Para generar el reporte JaCoCo y ejecutar la verificación configurada:

**Windows PowerShell:**

```powershell
.\mvnw.cmd verify
```

**Linux:**

```bash
./mvnw verify
```

El plugin JaCoCo está configurado en `pom.xml`. Genera el reporte HTML en `proyectoAquachile/target/site/jacoco/index.html` y configura una verificación mínima de **85 % de cobertura de líneas a nivel de módulo** (`BUNDLE`). La configuración excluye las clases de `Model`, `Dto`, `Config` y la clase principal de aplicación.

Si `verify` termina con error por incumplimiento del umbral, significa que la cobertura calculada no alcanzó el mínimo configurado. El reporte generado permite identificar paquetes y clases que requieren más pruebas.

**No se incluye en esta rama un reporte JaCoCo generado y versionado**, por lo que el porcentaje real del backend debe obtenerse ejecutando los comandos anteriores en el entorno local. La existencia de la regla de 85 % en el `pom.xml` no demuestra por sí sola que el backend alcance ese valor.

### Áreas cubiertas por las pruebas existentes

Las pruebas del panel interno incluyen escenarios relacionados con:

- Inicio de sesión, registro y persistencia de sesión.
- Carga del dashboard e indicadores.
- Registro y validación de candidatos.
- Gestión, edición, publicación y despublicación de ofertas.
- Consulta y administración de documentos CV.
- Creación de solicitudes y registro de evaluaciones.

Las pruebas del backend incluyen escenarios relacionados con:

- Autenticación JWT, cookies, cierre de sesión y protección CSRF.
- Autorización por roles.
- Administración de ofertas y validaciones.
- Registro público de postulaciones y seguridad de archivos CV.
- Gestión documental y análisis de CV.
- Anonimización de datos personales.
- Extracción de texto PDF y validación de evidencias.
- Resiliencia de proveedores de IA.
- Documentación OpenAPI y Swagger.

### Portal público

El portal público no cuenta actualmente con una suite automatizada propia. Se recomienda incorporar pruebas para búsqueda y filtros de ofertas, detalle público, validación de formulario, adjuntar CV y envío de postulaciones.

### Pruebas funcionales recomendadas para la demostración

- Iniciar sesión con los roles Analista y Evaluador y comprobar restricciones.
- Crear, editar, publicar y despublicar una oferta.
- Consultar y filtrar ofertas desde el portal público.
- Enviar una postulación con un CV de prueba válido.
- Verificar el rechazo de archivos inválidos o superiores a 5 MB.
- Consultar y descargar el CV desde el panel autorizado.
- Ejecutar un análisis de CV, revisar el resultado y registrar la validación humana.
- Crear una solicitud y registrar una evaluación.
- Reiniciar el backend y comprobar que los registros continúen disponibles en MySQL.

## Compilación de los proyectos

### Panel interno

Desde `frontend-aquachile`:

```bash
npm ci
npm run build
```

### Portal público

Desde `portal-postulantes-aquachile`:

```bash
npm ci
npm run build
```

### Backend

Desde `proyectoAquachile`:

**Windows:**

```powershell
.\mvnw.cmd package
```

**Linux:**

```bash
./mvnw package
```

Para incluir la comprobación de cobertura JaCoCo, utilizar `verify` en lugar de `package`.

## Seguridad y consideraciones de despliegue

La aplicación implementa controles de seguridad para el contexto del proyecto académico:

- JWT firmado con HS256 y almacenado en una cookie HttpOnly llamada `AQUACHILE_ACCESS`.
- Cookie JWT con `SameSite=Lax` y expiración configurable.
- Token CSRF obtenido desde `/api/auth/csrf` y enviado mediante el encabezado `X-CSRF-TOKEN` en operaciones de escritura protegidas.
- Contraseñas de usuarios almacenadas con BCrypt.
- Autorización de endpoints según los roles `ANALISTA` y `EVALUADOR`.
- Rutas públicas diferenciadas de las rutas administrativas.
- Validación de formato, tamaño y firma binaria real de los CV.
- Descarga de documentos mediante endpoints protegidos y cabeceras de seguridad.
- Anonimización de datos identificables antes de enviar texto para análisis con IA.

### Antes de desplegar en un servidor

La configuración del repositorio está orientada principalmente al entorno local y requiere ajustes antes de publicar una instancia accesible desde internet:

1. Cambiar todas las contraseñas y secretos de desarrollo.
2. Generar un `JWT_SECRET` aleatorio de al menos 32 bytes.
3. Configurar `JWT_COOKIE_SECURE=true` cuando se utilice HTTPS.
4. Actualizar CORS para permitir exclusivamente los dominios reales del panel y del portal.
5. Configurar la URL de API del panel interno; actualmente está escrita directamente en su servicio Axios.
6. Alinear el nombre de la base de datos entre Docker Compose y Spring.
7. Configurar almacenamiento persistente administrado y respaldos de la base de datos.
8. Configurar almacenamiento, permisos y respaldos de documentos.
9. Configurar las claves de IA y SMTP solo cuando esas integraciones sean necesarias.
10. Revisar logs y mensajes de error para evitar exponer información interna o secretos.
11. Mantener datos ficticios en demostraciones académicas y no cargar CV reales.

### Persistencia de MySQL en Docker

El `docker-compose.yml` actual levanta MySQL 8, pero no declara explícitamente un volumen con nombre para los datos. Para conservar la información de manera controlada al recrear el entorno, se recomienda configurar un volumen persistente y un procedimiento de respaldo antes de utilizar esta infraestructura como entorno permanente.

Además, el nombre de la base creada en Compose (`aquachile_db`) no coincide con el datasource predeterminado de Spring (`aquachile`). Ambos valores deberían alinearse al preparar un despliegue.

No se incluye una URL de producción en este README porque la rama revisada no declara una instancia pública de la aplicación.

## Scripts de inicio y detención

En la raíz se incluyen scripts para iniciar y detener los servicios principales junto con MySQL.

### Windows

Desde PowerShell, en la raíz del repositorio:

```powershell
& ".\iniciar-todo(Windows).bat"
```

Para detener los procesos y pausar MySQL:

```powershell
& ".\detener-todo(Windows).bat"
```

### Linux

Desde la raíz del repositorio:

```bash
chmod +x iniciar-todo-Linux.sh detener-todo-Linux.sh
./iniciar-todo-Linux.sh
```

Para detener los servicios:

```bash
./detener-todo-Linux.sh
```

Los scripts de inicio comprueban si faltan las dependencias de los frontends y ejecutan `npm install` cuando corresponde. Luego inician MySQL, Spring Boot, el panel interno y el portal público. Los logs se guardan en la carpeta `logs`, generada durante el arranque.

## Evidencias y documentación complementaria

- **Repositorio:** https://github.com/Lunalker/Proyecto-Aquachile
- **Rama documentada:** https://github.com/Lunalker/Proyecto-Aquachile/tree/main
- **Capturas y evidencias:** [Carpeta Capturas del proyecto](./Capturas%20del%20proyecto/)
- **Evidencias de pruebas visuales:** [Carpeta de pruebas](./Capturas%20del%20proyecto/Test/)
- **Swagger UI local:** http://localhost:8080/swagger-ui.html

Para la entrega académica se recomienda incorporar los documentos complementarios en una carpeta `documentacion/`:

```text
documentacion/
├── Manual_Usuario_AquaChile.pdf
├── Documento_Tecnico_Integracion_AquaChile.pdf
└── Informe_Pruebas_Cobertura_AquaChile.pdf
```

Los documentos anteriores son entregables separados del README. Deben agregarse al repositorio cuando estén listos para que sus rutas sean accesibles desde GitHub.

## Estado y limitaciones conocidas

La rama `main` contiene el panel interno, el portal público, el backend Spring Boot, la persistencia MySQL, autenticación JWT, documentación OpenAPI, administración y publicación de ofertas, recepción de postulaciones con CV, flujo de evaluación y análisis asistido por IA.

Aspectos conocidos que deben considerarse al ejecutar o preparar un despliegue:

- El datasource de Spring utiliza por defecto la base `aquachile`, mientras que Docker Compose inicializa `aquachile_db`.
- Docker Compose no declara explícitamente un volumen con nombre para la persistencia MySQL.
- La URL de API del panel interno está definida directamente en el servicio Axios.
- CORS contempla actualmente los dos orígenes locales (`localhost:5173` y `localhost:5174`).
- El reporte frontend versionado muestra 76,17 % de cobertura de líneas, por debajo del objetivo del 85 %.
- JaCoCo tiene configurado un umbral de 85 % de líneas, pero el porcentaje real del backend debe obtenerse ejecutando las pruebas y generando el reporte.
- El portal público no cuenta actualmente con pruebas automatizadas propias.
- No se declara una instancia pública de producción en esta rama.

---

**AquaChile · Proyecto académico de Vinculación con el Medio · Desarrollo Full Stack II · Duoc UC · 2026**
