# AquaChile — Plataforma de Reclutamiento y Evaluación Psicolaboral

MVP académico Full Stack para apoyar el proceso de reclutamiento, selección y evaluación psicolaboral. El proyecto integra un panel interno para el equipo de reclutamiento y evaluación, un portal público de oportunidades laborales y una API REST conectada a MySQL.

> **Contexto y uso:** proyecto académico de Desarrollo Full Stack II (DSY1104), Duoc UC, 2026. No es una plataforma corporativa oficial de AquaChile. Para la demostración se deben utilizar exclusivamente datos ficticios y documentos de prueba. No ingresar CV reales ni información personal sensible.

---

## Tabla de contenidos

- [Objetivo y alcance](#objetivo-y-alcance)
- [Arquitectura](#arquitectura)
- [Tecnologías](#tecnologías)
- [Funcionalidades](#funcionalidades)
- [Roles y permisos](#roles-y-permisos)
- [Modelo de datos y almacenamiento](#modelo-de-datos-y-almacenamiento)
- [API y Swagger](#api-y-swagger)
- [Estructura del repositorio](#estructura-del-repositorio)
- [Requisitos previos](#requisitos-previos)
- [Instalación y ejecución local](#instalación-y-ejecución-local)
- [Configuración mediante variables de entorno](#configuración-mediante-variables-de-entorno)
- [Cuentas de demostración y datos iniciales](#cuentas-de-demostración-y-datos-iniciales)
- [Pruebas y calidad](#pruebas-y-calidad)
- [Seguridad y consideraciones para despliegue](#seguridad-y-consideraciones-para-despliegue)
- [Scripts de inicio y detención](#scripts-de-inicio-y-detención)
- [Evidencias y documentación complementaria](#evidencias-y-documentación-complementaria)
- [Estado y limitaciones conocidas](#estado-y-limitaciones-conocidas)

---

## Objetivo y alcance

El sistema busca centralizar información y actividades del proceso de selección y evaluación psicolaboral. Permite administrar vacantes, recibir postulaciones desde un portal público, almacenar los CV asociados, revisar antecedentes con apoyo de inteligencia artificial y gestionar solicitudes y evaluaciones internas.

El flujo general es:

1. El analista crea una oferta laboral y la publica.
2. La oferta publicada queda disponible en el portal público.
3. El postulante consulta la vacante, completa el formulario y adjunta su CV.
4. El backend registra al candidato y la postulación, y conserva el documento asociado.
5. El analista revisa la postulación y puede solicitar un análisis asistido por IA.
6. El analista revisa y valida manualmente el análisis antes de que pueda ser utilizado como antecedente por el evaluador.
7. El analista crea una solicitud de evaluación y asigna un profesional responsable.
8. El evaluador consulta las solicitudes, registra la evaluación y actualiza su estado.

El proyecto contempla además calendario de citas, notificaciones en el panel y generación de preguntas de apoyo para entrevistas a partir de análisis previamente validados.

## Arquitectura

La solución utiliza un backend monolítico con Spring Boot y dos aplicaciones independientes desarrolladas en React:

- **Panel interno:** para analistas y profesionales evaluadores.
- **Portal de postulantes:** acceso público, sin inicio de sesión.
- **API REST:** concentra las reglas de negocio, autenticación, autorización y persistencia.
- **MySQL:** almacena entidades del proceso, metadatos y contenido binario de documentos.
- **Servicios externos:** integración configurable con proveedores de IA y servicio SMTP para correo.

```mermaid
flowchart TD
    A[Panel interno React<br/>localhost:5173]
    P[Portal público React<br/>localhost:5174]
    API[API REST Spring Boot<br/>localhost:8080]
    DB[(MySQL 8<br/>Docker Compose)]
    GEM[Google Gemini]
    GROQ[Groq - respaldo]
    MAIL[Servidor SMTP - opcional]

    A --> API
    P --> API
    API --> DB
    API --> GEM
    API -. respaldo si está configurado .-> GROQ
    API -. correo si está configurado .-> MAIL
```

### Direcciones locales

| Componente | Dirección |
|---|---|
| Panel interno | http://localhost:5173 |
| Portal público | http://localhost:5174 |
| API REST | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Especificación OpenAPI JSON | http://localhost:8080/v3/api-docs |
| MySQL | localhost:3306 |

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
| Correo | Spring Boot Mail / SMTP configurable |
| Pruebas | Vitest, React Testing Library, jest-dom, user-event, JUnit y Spring Boot Test |

Las versiones exactas de dependencias se encuentran en los manifiestos de cada módulo: `package.json` y `package-lock.json` en los frontends, y `pom.xml` en el backend.

## Funcionalidades

### Panel interno

| Módulo | Descripción |
|---|---|
| Inicio de sesión | Autenticación de usuarios internos y consulta de la sesión activa. |
| Dashboard | Vista general e indicadores de gestión. |
| Gestión de ofertas | Crear, consultar, editar, publicar y despublicar ofertas laborales. |
| Candidatos | Registrar, consultar y actualizar antecedentes de candidatos. |
| Postulaciones | Consultar postulaciones recibidas y su relación con la oferta y el candidato. |
| Documentos | Consultar y descargar documentos asociados a candidatos y postulaciones, según permisos. |
| Análisis de CV | Ejecutar análisis asistido por IA, consultar resultados y registrar revisión humana. |
| Solicitudes | Crear solicitudes de evaluación, relacionarlas con candidatos y postulaciones y asignar responsables. |
| Evaluaciones | Consultar solicitudes, registrar resultados y actualizar estados. |
| Calendario | Consultar y gestionar la planificación de citas desde el panel. |
| Notificaciones | Consultar avisos disponibles en la interfaz interna. |

### Portal público

El portal es independiente del panel interno y no requiere autenticación para consultar vacantes o enviar una postulación.

Incluye:

- Listado de ofertas publicadas.
- Búsqueda por texto.
- Filtros por categoría y modalidad.
- Consulta del detalle de una oferta.
- Formulario público de postulación.
- Adjuntar CV en PDF, DOC o DOCX, con un límite de 5 MB.
- Validación de campos y del archivo antes de enviar la postulación.
- Selección opcional de fecha y hora de cita.
- Mensaje de confirmación al registrar correctamente la postulación.

Las ofertas despublicadas o inexistentes no deben poder consultarse desde el detalle público ni recibir nuevas postulaciones.

### Análisis de CV mediante IA

El backend incorpora un flujo de análisis asistido que contempla:

1. Extracción de texto del documento compatible.
2. Anonimización de información personal identificable antes de construir la solicitud al proveedor de IA.
3. Comparación de antecedentes del CV con requisitos asociados al cargo.
4. Verificación de evidencias y construcción de un resultado estructurado.
5. Registro del resultado preliminar.
6. Revisión y validación humana por parte de un analista.
7. Consulta del análisis validado y generación de preguntas de apoyo para el proceso de entrevista.

**La IA es una herramienta de apoyo.** No debe tomar decisiones automáticas de contratación o descarte. Los resultados deben ser revisados por una persona responsable y no reemplazan una evaluación profesional.

La disponibilidad del análisis depende de configurar una clave válida para el proveedor de IA. La configuración contempla Gemini como proveedor principal y Groq como alternativa cuando se configura su clave.

## Roles y permisos

El backend reconoce dos roles internos:

| Rol | Responsabilidades principales |
|---|---|
| **ANALISTA** | Administrar ofertas, candidatos, postulaciones y documentos; crear solicitudes; ejecutar y validar análisis de CV; consultar el dashboard y gestionar cuentas internas autorizadas. |
| **EVALUADOR** | Consultar solicitudes y antecedentes autorizados; registrar evaluaciones; actualizar estados y consultar análisis de CV previamente validados. |

El portal público no requiere una cuenta interna. La autorización se aplica en el backend; ocultar una opción en la interfaz no sustituye la protección de los endpoints.

## Modelo de datos y almacenamiento

El backend utiliza entidades JPA relacionadas. Entre las principales se encuentran:

| Entidad | Responsabilidad |
|---|---|
| `Candidato` | Datos de identificación y contacto del postulante. |
| `OfertaLaboral` | Cargo, categoría, ubicación, modalidad, publicación, cupos, descripción, requisitos y beneficios. |
| `Postulacion` | Vincula un candidato con una oferta, registra la fecha y el estado de la postulación. |
| `DocumentoPostulacion` | Conserva el archivo CV y sus metadatos. |
| `DocumentoCandidato` | Conserva documentos asociados al registro interno del candidato. |
| `SolicitudEvaluacion` | Relaciona un candidato y, opcionalmente, una postulación con un responsable y un estado de evaluación. |
| `Evaluacion` | Registra el resultado asociado a una solicitud. |
| `RequisitoCargo` | Mantiene requisitos que pueden utilizarse en la evaluación de antecedentes. |
| `AnalisisCv` | Conserva información del análisis asistido por IA y su revisión. |
| `Usuario` | Cuentas internas, roles y estado de habilitación. |

### Relaciones principales

- Una oferta laboral puede recibir múltiples postulaciones.
- Un candidato puede registrar múltiples postulaciones.
- Cada postulación se vincula con una oferta y un candidato.
- El documento CV de una postulación se relaciona uno a uno con esa postulación.
- Una solicitud de evaluación se relaciona con un candidato y puede asociarse a una postulación.
- Una evaluación se vincula a una solicitud.

### Almacenamiento de CV

Los CV se almacenan en MySQL como contenido binario en la entidad `DocumentoPostulacion` (columna `LONGBLOB`), junto con metadatos como nombre original, tipo MIME, tamaño, fecha de carga y hash SHA-256.

La postulación conserva un identificador UUID y un nombre lógico de contenedor asociado al postulante. En la implementación actual, esa identificación se registra en la base de datos; no corresponde a una carpeta física ni a un bucket externo.

Se validan extensiones y firmas binarias de los formatos admitidos. El acceso a la consulta y descarga del documento se realiza a través de endpoints internos protegidos.

## API y Swagger

La API utiliza el prefijo `/api`. La documentación interactiva está disponible en:

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **OpenAPI JSON:** http://localhost:8080/v3/api-docs

Swagger agrupa las operaciones por módulo y documenta los mecanismos de autenticación y protección CSRF. Para las operaciones protegidas, se debe iniciar sesión desde la misma interfaz Swagger o utilizar un cliente que conserve la cookie JWT y envíe el encabezado CSRF requerido.

### Grupos principales de endpoints

| Recurso | Prefijo | Operaciones principales |
|---|---|---|
| Autenticación | `/api/auth` | CSRF, login, sesión actual, logout, registro y verificación de cuenta. |
| Candidatos | `/api/candidatos` | Listar, consultar, crear y actualizar candidatos. |
| Ofertas laborales | `/api/ofertas` | Consultar ofertas, crear, actualizar, publicar y despublicar. |
| Ofertas públicas | `/api/ofertas/publicas` | Listar vacantes publicadas y consultar su detalle sin autenticación. |
| Postulaciones | `/api/postulaciones` | Recibir postulaciones públicas y consultar postulaciones registradas internamente. |
| Documentos | `/api/documentos` | Subir, consultar y descargar documentos; acceder a funciones de análisis asociadas. |
| Solicitudes | `/api/solicitudes` | Crear y consultar solicitudes y actualizar sus estados. |
| Evaluaciones | `/api/evaluaciones` | Consultar y registrar evaluaciones. |
| Requisitos de cargo | `/api/requisitos-cargo` | Consultar, crear y eliminar requisitos de cargo. |
| Usuarios | `/api/usuarios` | Consultar evaluadores disponibles. |

La tabla es una orientación por recurso. Para revisar rutas, parámetros, modelos, respuestas y códigos HTTP exactos, utilizar Swagger UI o la especificación OpenAPI generada por el backend.

### Códigos HTTP relevantes

- **200 OK:** consulta o actualización exitosa.
- **201 Created:** recurso creado, como una postulación pública.
- **204 No Content:** operación o consulta sin cuerpo de respuesta.
- **400 Bad Request:** datos o archivo inválidos.
- **401 Unauthorized:** falta autenticación válida.
- **403 Forbidden:** rol insuficiente o token CSRF inválido.
- **404 Not Found:** recurso inexistente o no disponible públicamente.
- **409 Conflict:** conflicto, por ejemplo, una postulación duplicada.
- **413 Payload Too Large:** archivo superior al límite permitido.

## Estructura del repositorio

```text
Proyecto-Aquachile/
├── frontend-aquachile/                 # Panel interno React
│   ├── src/
│   │   ├── components/                 # Componentes compartidos
│   │   ├── context/                    # Contexto de autenticación
│   │   ├── pages/                      # Vistas del panel
│   │   │   └── test/                   # Pruebas de interfaz
│   │   ├── services/                   # Comunicación HTTP con la API
│   │   └── utils/                      # Funciones auxiliares y validaciones
│   ├── package.json
│   └── package-lock.json
│
├── portal-postulantes-aquachile/       # Portal público React
│   ├── src/
│   │   ├── componet/                   # Componentes del portal
│   │   ├── services/                   # Comunicación HTTP con la API
│   │   └── utils/                      # Utilidades del portal
│   ├── package.json
│   └── package-lock.json
│
├── proyectoAquachile/                  # Backend Spring Boot
│   ├── src/main/java/com/example/proyectoAquachile/
│   │   ├── Config/                     # Inicialización y OpenAPI
│   │   ├── Controller/                 # Endpoints REST
│   │   ├── Dto/                        # Objetos de transferencia
│   │   ├── Model/                      # Entidades JPA
│   │   ├── Repository/                 # Persistencia
│   │   ├── Security/                   # JWT y autorización
│   │   └── Service/                    # Lógica de negocio e IA
│   ├── src/main/resources/
│   │   └── application.properties      # Configuración Spring
│   ├── src/test/                       # Pruebas backend
│   ├── docker-compose.yml              # MySQL 8
│   ├── pom.xml
│   ├── mvnw
│   └── mvnw.cmd
│
├── Capturas del proyecto/              # Evidencias visuales
├── iniciar-todo(Windows).bat           # Arranque conjunto en Windows
├── iniciar-todo-Linux.sh                # Arranque conjunto en Linux
├── detener-todo(Windows).bat            # Detención en Windows
├── detener-todo-Linux.sh                # Detención en Linux
└── README.md
```

## Requisitos previos

Instalar y tener disponibles:

- **Git**, para clonar el repositorio.
- **JDK 21**, requerido por el backend.
- **Node.js** compatible con Vite 8 y npm.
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

### 1. Clonar la rama

Los siguientes comandos descargan la rama `Testeo-raro`:

```bash
git clone --branch Testeo-raro --single-branch https://github.com/Lunalker/Proyecto-Aquachile.git
cd Proyecto-Aquachile
```

### 2. Iniciar MySQL con Docker Compose

Desde la raíz del repositorio:

```bash
cd proyectoAquachile
docker compose up -d
docker compose ps
```

El archivo `docker-compose.yml` utiliza la imagen `mysql:8.0` y expone el puerto 3306. La configuración del contenedor define una contraseña `root` de desarrollo y crea inicialmente la base `aquachile_db`.

> **Importante:** el datasource de Spring está configurado por defecto para conectarse a una base llamada `aquachile` y utiliza `createDatabaseIfNotExist=true`. Por ello, con la configuración actual, MySQL puede terminar conteniendo `aquachile_db` (creada por Compose) y `aquachile` (creada por Spring). Conviene alinear ambos nombres antes de utilizar otra configuración o preparar un despliegue.

### 3. Configurar e iniciar el backend

Abrir una terminal nueva en la carpeta `proyectoAquachile`. En Windows PowerShell:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "root"
$env:AQUACHILE_ANALISTA_PASSWORD = "CambiarClaveAnalistaLocal"
$env:AQUACHILE_EVALUADOR_PASSWORD = "CambiarClaveEvaluadorLocal"
$env:JWT_SECRET = "CambiarPorUnaClaveLocalDeAlMenos32Bytes"
$env:JWT_COOKIE_SECURE = "false"

.\mvnw.cmd spring-boot:run
```

En Linux:

```bash
export DB_USERNAME="root"
export DB_PASSWORD="root"
export AQUACHILE_ANALISTA_PASSWORD="CambiarClaveAnalistaLocal"
export AQUACHILE_EVALUADOR_PASSWORD="CambiarClaveEvaluadorLocal"
export JWT_SECRET="CambiarPorUnaClaveLocalDeAlMenos32Bytes"
export JWT_COOKIE_SECURE="false"

./mvnw spring-boot:run
```

Los valores son ejemplos para un entorno local. Reemplazarlos por claves propias; nunca utilizar contraseñas de demostración en un servidor público.

Al terminar el arranque, la API debería responder en http://localhost:8080/api.

### 4. Iniciar el panel interno

Abrir otra terminal desde la raíz del repositorio:

```bash
cd frontend-aquachile
npm ci
npm run dev -- --port 5173
```

Panel interno: http://localhost:5173

### 5. Iniciar el portal público

Abrir una tercera terminal desde la raíz del repositorio:

```bash
cd portal-postulantes-aquachile
npm ci
npm run dev -- --port 5174
```

Portal público: http://localhost:5174

El portal admite configurar la URL base de la API mediante `VITE_API_BASE_URL`. Si no se define, utiliza `http://localhost:8080/api`.

El servicio HTTP del panel interno utiliza actualmente `http://localhost:8080/api` como URL base fija en su archivo de servicios.

### 6. Verificar Swagger

Con el backend activo, abrir:

http://localhost:8080/swagger-ui.html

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

Spring Boot lee la configuración desde variables de entorno y también permite importar un archivo `.env` opcional desde la carpeta del backend o desde la raíz del repositorio. No se debe subir un archivo `.env` con secretos al control de versiones.

| Variable | Uso | Valor local por defecto |
|---|---|---|
| `DB_USERNAME` | Usuario MySQL | `root` |
| `DB_PASSWORD` | Contraseña MySQL | `root` |
| `AQUACHILE_ANALISTA_PASSWORD` | Contraseña inicial de la cuenta analista | `admin123` |
| `AQUACHILE_EVALUADOR_PASSWORD` | Contraseña inicial de la cuenta evaluador | `user123` |
| `JWT_SECRET` | Secreto de firma JWT HS256; mínimo 32 bytes | Secreto de desarrollo definido en `application.properties` |
| `JWT_ISSUER` | Emisor incluido en el JWT | `aquachile-api` |
| `JWT_TTL_MINUTES` | Duración del token en minutos | `20` |
| `JWT_COOKIE_SECURE` | Marca Secure de la cookie JWT; `true` para HTTPS | `false` |
| `AQUACHILE_INVITE_CODE` | Código opcional para registro interno controlado | Vacío |
| `GEMINI_API_KEY` | Clave del proveedor principal de IA | Vacío |
| `GROQ_API_KEY` | Clave del proveedor de respaldo de IA | Vacío |
| `MAIL_HOST` | Servidor SMTP | `smtp.gmail.com` |
| `MAIL_PORT` | Puerto SMTP | `587` |
| `MAIL_USERNAME` | Usuario/cuenta SMTP | Vacío |
| `MAIL_PASSWORD` | Clave SMTP o contraseña de aplicación | Vacío |
| `VITE_API_BASE_URL` | URL de la API para el portal público | `http://localhost:8080/api` |

### Consideraciones sobre variables

- `JWT_SECRET` debe tener al menos 32 bytes para HS256. Debe ser aleatorio, privado y diferente en cada entorno.
- `JWT_COOKIE_SECURE` debe permanecer en `false` solo para desarrollo local HTTP. En un despliegue HTTPS se debe configurar en `true`.
- Si no se configuran claves de IA, las funciones que dependen de proveedores externos no podrán completar llamadas reales.
- Las variables `MAIL_*` son necesarias únicamente para habilitar el envío de correo SMTP.
- `VITE_API_BASE_URL` se utiliza en el portal público. La URL del servicio HTTP del panel interno está fijada actualmente en su archivo de servicios.
- La lista de orígenes CORS permitidos también está definida en `SecurityConfig.java` y actualmente contempla `localhost:5173` y `localhost:5174`.

## Cuentas de demostración y datos iniciales

En el primer inicio del backend se crean dos cuentas internas si no existen previamente:

| Usuario | Rol | Variable que determina la contraseña |
|---|---|---|
| `analista` | `ANALISTA` | `AQUACHILE_ANALISTA_PASSWORD` |
| `evaluador` | `EVALUADOR` | `AQUACHILE_EVALUADOR_PASSWORD` |

Si no se definen esas variables, el código utiliza las contraseñas locales de respaldo `admin123` para `analista` y `user123` para `evaluador`. Son valores de desarrollo y no deben utilizarse en un despliegue accesible públicamente.

También se cargan tres ofertas laborales ficticias iniciales cuando la tabla de ofertas está vacía. Son datos de demostración y pueden administrarse desde el panel interno.

## Pruebas y calidad

### Panel interno

El proyecto del panel incluye pruebas con Vitest, React Testing Library, jest-dom y user-event.

Desde la carpeta `frontend-aquachile`:

```bash
npm ci
npm run test:run
```

Para ejecutar Vitest en modo interactivo:

```bash
npm run test
```

El paquete también declara el comando `test:coverage`. Para generar cobertura con Vitest debe estar instalado un proveedor compatible, como `@vitest/coverage-v8`, y configurado en las dependencias del frontend.

### Backend

El backend dispone de pruebas automatizadas en `src/test`. Para ejecutarlas desde la carpeta `proyectoAquachile`:

En Windows:

```powershell
.\mvnw.cmd test
```

En Linux:

```bash
./mvnw test
```

### Compilación de los frontends

Panel interno:

```bash
cd frontend-aquachile
npm ci
npm run build
```

Portal público:

```bash
cd portal-postulantes-aquachile
npm ci
npm run build
```

### Alcance actual de las pruebas

En esta rama hay pruebas automatizadas para el panel interno y para el backend. No se identificó una suite automatizada propia del portal público.

El proyecto aún debe completar la configuración de herramientas de cobertura: el paquete del panel no declara un proveedor de cobertura Vitest y el `pom.xml` del backend no configura JaCoCo. Por lo tanto, **no se declara en este README un porcentaje de cobertura ni se afirma que se haya alcanzado el 85% exigido por la pauta**. Para reportarlo se deben configurar ambas herramientas, ejecutar las suites y conservar los reportes generados. También se recomienda incorporar pruebas del portal público y pruebas de integración del flujo completo.

Escenarios prioritarios para la validación funcional:

- Inicio de sesión, cierre de sesión y control de acceso por roles.
- Crear, editar, publicar y despublicar ofertas.
- Listar y filtrar ofertas en el portal público.
- Registrar una postulación con archivo CV válido.
- Rechazar archivos con formato o tamaño no permitido.
- Consultar y descargar el CV desde el panel autorizado.
- Ejecutar un análisis de CV y guardar su revisión humana.
- Crear solicitudes y actualizar estados de evaluación.
- Comprobar que el flujo completo persista información en MySQL.

## Seguridad y consideraciones para despliegue

La aplicación implementa varios controles de seguridad para el contexto académico:

- JWT firmado con HS256 y almacenado en una cookie HttpOnly llamada `AQUACHILE_ACCESS`.
- Cookie JWT con `SameSite=Lax` y expiración configurable.
- Token CSRF obtenido desde `/api/auth/csrf` y enviado mediante el encabezado `X-CSRF-TOKEN` en operaciones de escritura protegidas.
- Contraseñas de usuarios almacenadas con BCrypt.
- Autorización de endpoints según los roles `ANALISTA` y `EVALUADOR`.
- Rutas públicas diferenciadas de las rutas administrativas.
- Validación de formato, tamaño y firma binaria de los CV.
- Descarga de documentos mediante endpoints protegidos y cabeceras de seguridad.
- Anonimización de datos identificables antes de enviar texto para análisis con IA.

### Antes de desplegar en un servidor

La configuración del repositorio está orientada al entorno local y requiere ajustes antes de publicar una instancia accesible desde internet:

1. Cambiar todas las contraseñas y secretos de desarrollo.
2. Generar un `JWT_SECRET` aleatorio de al menos 32 bytes.
3. Configurar `JWT_COOKIE_SECURE=true` cuando se utilice HTTPS.
4. Actualizar CORS para permitir exclusivamente los dominios reales del panel y del portal.
5. Configurar la URL de API del panel interno; actualmente está escrita directamente en su servicio Axios.
6. Configurar una base de datos persistente y credenciales de mínimo privilegio.
7. Configurar almacenamiento y respaldos de documentos, así como respaldos de la base de datos.
8. Configurar las claves de IA y SMTP solo cuando esas integraciones sean necesarias.
9. Mantener datos ficticios en demostraciones académicas y no cargar CV reales.
10. Revisar los logs y evitar exponer mensajes internos o secretos.

### Persistencia de MySQL en Docker

El `docker-compose.yml` actual levanta MySQL 8, pero no declara explícitamente un volumen con nombre para los datos. Para conservar datos de manera controlada al recrear contenedores, se recomienda configurar un volumen persistente y un procedimiento de respaldo antes de utilizar esta infraestructura como entorno de entrega permanente.

Además, el nombre de la base creada en Compose (`aquachile_db`) no coincide con el datasource predeterminado de Spring (`aquachile`). Ambos valores deberían alinearse al preparar un despliegue.

No se incluye una URL de producción en este README porque esta rama no declara una instancia pública de la aplicación.

## Scripts de inicio y detención

En la raíz se incluyen scripts para iniciar y detener los tres servicios principales junto con MySQL.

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
- **Rama documentada:** https://github.com/Lunalker/Proyecto-Aquachile/tree/Testeo-raro
- **Capturas y evidencias:** [Carpeta Capturas del proyecto](./Capturas%20del%20proyecto/)
- **Pruebas visuales disponibles:** [Carpeta de evidencias de pruebas](./Capturas%20del%20proyecto/Test/)
- **Documentación interactiva de API en local:** http://localhost:8080/swagger-ui.html

Este README describe la puesta en marcha y el funcionamiento general. El manual de usuario, el documento técnico de integración y el informe de cobertura deben mantenerse como entregables separados cuando estén disponibles.

## Estado y limitaciones conocidas

La rama documentada contiene el panel interno, el portal público, el backend Spring Boot, la persistencia MySQL, autenticación JWT, documentación OpenAPI, administración y publicación de ofertas, recepción de postulaciones con CV, flujo de evaluación y análisis asistido por IA.

Antes de considerar la solución lista para una entrega desplegada, se deben revisar los puntos pendientes indicados en este README, especialmente:

- Alinear el nombre de la base de datos entre Docker Compose y Spring.
- Configurar un volumen persistente explícito para MySQL.
- Externalizar y endurecer secretos y credenciales.
- Adaptar CORS y URLs de API para los dominios definitivos.
- Configurar cobertura frontend y backend y publicar reportes reales.
- Incorporar pruebas automatizadas para el portal público y validar el recorrido integrado.
- Completar documentación de usuario y documentación técnica separada.

---

**AquaChile · Proyecto académico de Vinculación con el Medio · Desarrollo Full Stack II · Duoc UC · 2026**
