
# NutriComunidad — API

**NutriComunidad** es una plataforma que conecta comercios, organizaciones sociales y familias para aprovechar alimentos que todavía son aptos para consumo y promover una alimentación saludable:

- los **comercios** donan alimentos y llevan su inventario por lotes;
- las **organizaciones** reclaman donaciones, atienden solicitudes de apoyo y registran entregas;
- los **beneficiarios** piden apoyo, registran sus alergias y preferencias, y reciben recetas recomendadas para su familia;
- el **administrador** valida organizaciones y mantiene los catálogos de alimentos y recetas.

Este repositorio contiene el **backend (API REST)**, hecho con Spring Boot. Guarda sus datos en **PostgreSQL (Neon)** con `JdbcTemplate`, usa autenticación con **JWT y roles**, y está publicado en **Render** con Docker.

## Enlaces

| |                                                                                   |
|---|-----------------------------------------------------------------------------------|
| API publicada (Render) | https://nutricom-backend.onrender.com                                             |
| Comprobar la API | https://nutricom-backend.onrender.com/api/health                                  |
| Comprobar la base de datos | https://nutricom-backend.onrender.com/api/health/db                               |
| Frontend (Vercel) | Carolina : https://proyecto-nutri-cominidad.vercel.app/    <br/> Jaime: https://nutricom-frontend.vercel.app/          | 
| Repositorio del frontend | Carolina: https://github.com/linn-reyes/Proyecto_NutriCominidad     <br/> Jaime: https://github.com/JSMki/nutricom-frontend.git |

## Integrantes

- Jaime Iván Sánchez Romero — sanchezrjaimei@gmail.com
- Carolina Reyes Pitones — reypit16@gmail.com

## Tecnologías

- Java 17 y Spring Boot 4.1.2 (Gradle)
- PostgreSQL en Neon, con `JdbcTemplate`
- JWT (`java-jwt`) y BCrypt para contraseñas
- Docker y Render para el despliegue
- Postman para probar los endpoints

## Roles y qué puede hacer cada uno

| Rol | Qué puede hacer |
|---|---|
| **admin** | Valida o rechaza organizaciones (en orden de llegada), administra usuarios y roles, alimentos, categorías y recetas, elimina comercios, consulta todos los beneficiarios, solicitudes, entregas y donaciones. |
| **comercio** | Registra y edita **su** comercio; crea, edita y elimina **sus** donaciones; ve quién las reclamó y **acepta el siguiente reclamo** de la cola; administra **sus** inventarios y lotes. |
| **organizacion** | Registra y edita **su** organización (queda pendiente hasta que el admin la valida); ya validada, **reclama donaciones** disponibles y **confirma** las que recibe; **atiende la siguiente solicitud** pendiente y gestiona sus entregas; registra beneficiarios sin cuenta; administra **sus** inventarios y lotes. |
| **beneficiario** | Completa **su** perfil familiar, alergias y preferencias; crea, edita y elimina **sus** solicitudes de apoyo; consulta recetas y **recetas recomendadas** para su familia. |

Todas las cuentas pueden consultar los catálogos (alimentos, categorías, unidades, recetas, comercios y organizaciones activas). Cuando un rol no tiene permiso, la API responde **403**.

## Requisitos

- JDK 17
- Una base de datos PostgreSQL en Neon
- Postman (opcional, para probar)

## Configuración

1. Clona el repositorio.
2. Copia `.env.example` a `.env` y llena tus datos. El archivo `.env` **no se sube** a GitHub (está en `.gitignore`).

| Variable | Para qué sirve | Ejemplo |
|---|---|---|
| `DB_URL` | URL JDBC de Neon (con `sslmode=require`) | `jdbc:postgresql://<host-neon>/neondb?sslmode=require` |
| `DB_USER` | Usuario de Neon | `neondb_owner` |
| `DB_PASSWORD` | Contraseña de Neon | — |
| `JWT_SECRET` | Clave para firmar los tokens (mínimo 32 caracteres) | — |
| `JWT_EXPIRACION_HORAS` | Horas que dura un token (opcional, 8 por defecto) | `8` |
| `CORS_ORIGENES` | Orígenes que pueden llamar a la API, separados por comas. Nunca `*` | `https://<tu-frontend>.vercel.app,http://localhost:*` |
| `PORT` | Puerto (opcional, 8080 por defecto) | `8080` |

## Cómo correrlo

En Windows:

```powershell
.\gradlew.bat bootRun
```

En macOS/Linux:

```bash
./gradlew bootRun
```

La API queda en `http://localhost:8080`. Para comprobarla: `GET /api/health` responde `OK` y `GET /api/health/db` responde `Database OK` si la conexión con Neon funciona.

## Base de datos

Los scripts SQL de la base están en la carpeta [`sql/`](sql). El esquema está en PostgreSQL y agrupa las tablas en:

- **Cuentas:** `roles` y `usuarios`.
- **Perfiles:** `beneficiarios`, `comercios` y `organizaciones`, cada uno ligado a su cuenta. Los beneficiarios también pueden ser registrados por una organización, sin cuenta.
- **Catálogos:** `categorias`, `unidades_medida`, `alimentos`, `alergias` y `tipos_preferencia`.
- **Donaciones:** `donaciones`, `detalle_donaciones` y `reclamos_donaciones`.
- **Solicitudes:** `solicitudes`, `solicitud_alimentos` y `entregas`.
- **Inventario:** `inventarios` (de un comercio o de una organización) y `lotes`.
- **Recetas:** `recetas` y `receta_ingredientes`.

## Despliegue en Render

1. El proyecto incluye `Dockerfile` y `.dockerignore`.
2. En Render se crea un **Web Service** con Docker a partir de la rama `main`.
3. En **Environment** se configuran `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` y `CORS_ORIGENES`, este último con la URL del frontend en Vercel.
4. Al publicar, `/api/health` y `/api/health/db` deben responder en la dirección pública.

## Autenticación y errores

- **Registro:** `POST /api/auth/registro` con `name`, `email`, `password` y `role` (`beneficiario`, `comercio` u `organizacion`; no se puede registrar `admin`). Opcionalmente puede incluir el perfil del rol (`beneficiario`, `comercio` u `organizacion`) para crear la cuenta y el perfil en una sola transacción.
- **Inicio de sesión:** `POST /api/auth/login` con `email` y `password` (y `role` opcional). Regresa `{ "token": "...", "user": { ... } }`.
- **Usuario del token:** `GET /api/auth/yo`.
- Todas las rutas `/api/**` piden el header `Authorization: Bearer <token>`, menos login, registro y health.
- Las contraseñas se guardan con **BCrypt** y nunca se regresan en una respuesta.
- Todos los errores responden `{ "message": "..." }` con su código:

| Código | Cuándo |
|---|---|
| `400` | Datos inválidos (validaciones de `@Valid` o reglas del servicio) |
| `401` | Sin token, o con un token inválido o vencido |
| `403` | El rol no tiene permiso, o el registro no es tuyo |
| `404` | El registro no existe |
| `409` | Conflicto con los datos: duplicados, estados que no permiten la acción o llaves foráneas |

## Endpoints

"Sesión" quiere decir cualquier cuenta con token. Las rutas `/mine` y `/mia` siempre toman el perfil del token, nunca del body.

### Autenticación y salud

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| POST | `/api/auth/registro` | Público | Crea una cuenta (y opcionalmente su perfil); `201` |
| POST | `/api/auth/login` | Público | Inicia sesión y regresa el token |
| GET | `/api/auth/yo` | Sesión | Datos del usuario del token |
| GET | `/api/health` | Público | Comprueba que la API responde |
| GET | `/api/health/db` | Público | Comprueba la conexión con Neon |

### Usuarios — `/api/usuarios`

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/usuarios` | admin | Lista las cuentas |
| GET | `/api/usuarios/{id}` | admin | Una cuenta |
| POST | `/api/usuarios` | admin | Crea una cuenta (contraseña con BCrypt) |
| PUT | `/api/usuarios/{id}` | admin | Edita una cuenta; `password` es opcional |
| PATCH | `/api/usuarios/{id}/rol` | admin | Cambia el rol de una cuenta que aún no tiene perfil |
| DELETE | `/api/usuarios/{id}` | admin | Elimina una cuenta; `409` si tiene registros relacionados |

### Organizaciones — `/api/organizaciones`

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/organizaciones` | Sesión | Organizaciones activas |
| GET | `/api/organizaciones/{id}` | Sesión | Una organización |
| GET | `/api/organizaciones/mia` | organizacion | Mi organización |
| POST | `/api/organizaciones` | organizacion | Registra mi organización (queda `pendiente`); `201` |
| PUT | `/api/organizaciones/mia` | organizacion | Edita mi organización |
| GET | `/api/organizaciones/todas` | admin | Todas, en cualquier estado |
| GET | `/api/organizaciones/pendientes` | admin | Pendientes, en orden de llegada |
| POST | `/api/organizaciones/validar` | admin | Valida la siguiente pendiente de la **cola (FIFO)** |
| PUT | `/api/organizaciones/{id}/estado` | admin | Activa o rechaza una pendiente (`{ "estado": "activo" }`) |

### Comercios — `/api/commerces`

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/commerces` | Sesión | Lista de comercios |
| GET | `/api/commerces/{id}` | Sesión | Un comercio |
| GET | `/api/commerces/{id}/donations` | Sesión | Donaciones de un comercio |
| GET | `/api/commerces/mine` | comercio | Mi comercio |
| POST | `/api/commerces` | comercio | Registra mi comercio; `201` |
| PUT | `/api/commerces/mine` | comercio | Edita mi comercio |
| DELETE | `/api/commerces/{id}` | admin | Elimina un comercio; `409` si ya tiene donaciones |

### Beneficiarios — `/api/beneficiarios`

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/beneficiarios/catalogos` | Sesión | Catálogos de alergias y tipos de preferencia |
| GET | `/api/beneficiarios/mia` | beneficiario | Mi perfil familiar |
| POST | `/api/beneficiarios` | beneficiario, organizacion | El beneficiario crea su perfil, o la organización registra a alguien sin cuenta; `201` |
| PUT | `/api/beneficiarios/mia` | beneficiario | Edita mi perfil |
| GET / PUT | `/api/beneficiarios/mia/preferencias` | beneficiario | Consulta o reemplaza mis preferencias |
| GET / PUT | `/api/beneficiarios/mia/alergias` | beneficiario | Consulta o reemplaza mis alergias |
| GET | `/api/beneficiarios/registrados` | organizacion | Beneficiarios que registró mi organización |
| PUT | `/api/beneficiarios/registrados/{id}` | organizacion | Edita un beneficiario registrado por mi organización |
| GET / PUT | `/api/beneficiarios/registrados/{id}/preferencias` | organizacion | Preferencias de un beneficiario registrado |
| GET / PUT | `/api/beneficiarios/registrados/{id}/alergias` | organizacion | Alergias de un beneficiario registrado |
| GET | `/api/beneficiarios` | admin | Todos los beneficiarios |
| GET / PUT / DELETE | `/api/beneficiarios/{id}` | admin | Consulta, edita o elimina un beneficiario |
| GET / PUT | `/api/beneficiarios/{id}/preferencias` | admin | Preferencias de un beneficiario |
| GET / PUT | `/api/beneficiarios/{id}/alergias` | admin | Alergias de un beneficiario |

### Alimentos, categorías y unidades

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/foods` | Sesión | Lista de alimentos; filtros `?estado=activo` y `?idCategoria=3` |
| GET | `/api/foods/{id}` | Sesión | Un alimento, con su categoría y unidad |
| POST | `/api/foods` | admin | Crea un alimento; `201` |
| PUT | `/api/foods/{id}` | admin | Edita un alimento |
| DELETE | `/api/foods/{id}` | admin | Elimina un alimento; `409` si ya se usa (mejor marcarlo `inactivo`) |
| GET | `/api/categories` | Sesión | Categorías con su total de alimentos |
| GET | `/api/categories/{id}` | Sesión | Una categoría |
| POST | `/api/categories` | admin | Crea una categoría; `409` si el nombre ya existe |
| PUT | `/api/categories/{id}` | admin | Edita una categoría |
| DELETE | `/api/categories/{id}` | admin | Elimina una categoría; `409` si tiene alimentos |
| GET | `/api/units` | Sesión | Unidades de medida (solo lectura) |

### Donaciones — `/api/donations`

Una donación pasa por **disponible → asignada → entregada**.

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/donations` | admin, comercio, organizacion | Lista; `?estado=disponible` para las que se pueden reclamar |
| GET | `/api/donations/{id}` | admin, comercio, organizacion | Una donación |
| GET | `/api/donations/{id}/details` | admin, comercio, organizacion | Alimentos y cantidades de la donación |
| GET | `/api/donations/mine` | comercio | Mis donaciones |
| POST | `/api/donations` | comercio | Crea una donación con sus alimentos (en una transacción); `201` |
| PUT | `/api/donations/{id}` | comercio (la suya) | Edita mientras esté disponible |
| DELETE | `/api/donations/{id}` | comercio (la suya) | Elimina mientras esté disponible |
| GET | `/api/donations/{id}/claims` | comercio (la suya) | Reclamos en orden de llegada |
| POST | `/api/donations/{id}/claims/accept-next` | comercio (la suya) | Asigna la donación a la **primera organización que la reclamó (cola FIFO)** |
| POST | `/api/donations/{id}/claims` | organizacion (activa) | Reclama una donación disponible; `201` |
| GET | `/api/donations/claims/mine` | organizacion | Mis reclamos |
| GET | `/api/donations/received` | organizacion | Donaciones asignadas a mi organización |
| PUT | `/api/donations/{id}/receive` | organizacion (la asignada) | Confirma la recepción (queda `entregada`) |

### Solicitudes de apoyo y entregas

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/requests` | admin, organizacion | Solicitudes pendientes |
| GET | `/api/requests/served` | admin, organizacion | Solicitudes asignadas (la organización ve las suyas) |
| GET | `/api/requests/mine` | beneficiario | Mis solicitudes |
| GET | `/api/requests/{id}` | admin, organizacion, beneficiario (dueños) | Una solicitud con sus alimentos |
| POST | `/api/requests` | beneficiario | Crea una solicitud con sus alimentos; `201` |
| PUT | `/api/requests/{id}` | admin, beneficiario (dueño) | Edita mientras esté pendiente |
| DELETE | `/api/requests/{id}` | admin, beneficiario (dueño) | Elimina mientras esté pendiente |
| POST | `/api/requests/serve` | organizacion (activa) | Atiende la **solicitud pendiente más antigua** y crea su entrega |
| GET | `/api/deliveries` | admin | Todas las entregas |
| GET | `/api/deliveries/mine` | organizacion | Entregas de mi organización |
| GET | `/api/deliveries/{id}` | admin, organizacion (dueña) | Una entrega |
| PUT | `/api/deliveries/{id}` | admin, organizacion (dueña) | Edita fecha, responsable u observaciones mientras esté pendiente |
| POST | `/api/deliveries/{id}/complete` | admin, organizacion (dueña) | Marca la entrega como `entregada` y la solicitud como `atendida` |

### Inventarios y lotes

El dueño (comercio u organización) sale del token. La **cantidad disponible** de un inventario es la suma de sus lotes y se recalcula sola. Los lotes salen **en orden de caducidad**, con un aviso calculado (Caducado, Caduca pronto, Pasó consumo preferente o Vigente).

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/inventories/mine` | comercio, organizacion | Mis inventarios |
| GET | `/api/inventories/{id}` | dueño | Un inventario |
| GET | `/api/inventories/{id}/lots` | dueño | Lotes de un inventario |
| POST | `/api/inventories` | comercio, organizacion | Crea un inventario de un alimento; `409` si ya existe |
| PUT | `/api/inventories/{id}` | dueño | Cambia el alimento o el estado |
| DELETE | `/api/inventories/{id}` | dueño | Elimina; `409` si todavía tiene lotes |
| GET | `/api/lots/mine` | comercio, organizacion | Todos mis lotes, en orden de caducidad |
| GET | `/api/lots/{id}` | dueño | Un lote |
| POST | `/api/lots` | dueño del inventario | Registra un lote (el número `L-001` se genera solo); `201` |
| PUT | `/api/lots/{id}` | dueño | Edita un lote |
| DELETE | `/api/lots/{id}` | dueño | Elimina; `409` si ya está en una donación |

### Recetas — `/api/recipes`

| Método | Ruta | Acceso | Qué hace |
|---|---|---|---|
| GET | `/api/recipes` | Sesión | Recetas con su costo por porción |
| GET | `/api/recipes/{id}` | Sesión | Una receta |
| GET | `/api/recipes/{id}/ingredients` | Sesión | Ingredientes (cantidad o "al gusto", con su unidad) |
| GET | `/api/recipes/recommended` | beneficiario | Recetas ordenadas por lo que le costarían a **mi familia**; `?presupuesto=150` para ver solo las que alcanzan |
| POST | `/api/recipes` | admin | Crea una receta con sus ingredientes (en una transacción); `201` |
| PUT | `/api/recipes/{id}` | admin | Edita una receta y reemplaza sus ingredientes |
| DELETE | `/api/recipes/{id}` | admin | Elimina una receta y sus ingredientes |

## Estructuras de datos

Están en `src/main/java/com/example/nutricom/structures/` (`Node`, `SinglyLinkedList` y `Queue`). Los datos se guardan en PostgreSQL; las estructuras se usan para procesar en orden lo que viene de la base:

| Estructura | Dónde se usa |
|---|---|
| `Queue` (FIFO) | Validar organizaciones pendientes en orden de llegada (`OrganizationService`) y asignar cada donación a la primera organización que la reclamó (`DonationService`) |

## Probar con Postman

La colección está en `Postman/NutriCom.postman_collection.json`, con una carpeta por módulo y pruebas automáticas de cada código de respuesta.

1. En Postman, **Import** → elige el archivo de la colección.
2. Las variables `Url` y `baseUrl` apuntan a Render. Para probar en tu computadora, cámbialas a `http://localhost:8080/api` y `http://localhost:8080`.
3. Corre cada carpeta completa con el **Runner** (clic derecho → *Run folder*). Las primeras peticiones de cada carpeta inician sesión, guardan los tokens y preparan sus propios datos de prueba; la mayoría los borra al final, así que se pueden correr varias veces.

Los usuarios de prueba de cada rol se entregan en el comentario de Brightspace.

## Estructura del proyecto

```text
src/main/java/com/example/nutricom/
├── controllers/   # reciben la petición y regresan la respuesta
├── services/      # reglas de negocio y validaciones (404, 403, 409...)
├── repositories/  # consultas SQL con JdbcTemplate (valores siempre con ?)
├── models/        # records que representan las filas de la base
├── dto/           # lo que entra (con @Valid) y lo que sale
├── security/      # AuthInterceptor, @RequiereRol, roles y CORS
├── errors/        # ManejadorErrores: todos los errores como { "message" }
└── structures/    # Node, SinglyLinkedList y Queue
```

## Convenciones de trabajo

- **Ramas:** `main` (la versión publicada, de donde despliega Render), `develop` (donde se integra el trabajo) y ramas de trabajo `feature/...`, `fix/...` o `docs/...` que salen de `develop` y regresan por pull request.
- **Commits:** formato `tipo: descripción`, por ejemplo `feat: agrega login con JWT` o `fix: responde 404 cuando no existe el reporte`.
- **Pull requests:** título con la misma convención, descripción de lo que se hizo y al menos un label (`feature`, `fix` o `docs`). Cada uno lo aprueba otro integrante antes del merge.