
# NutriComunidad

Plataforma que conecta mercados, comercios, productores locales, organizaciones sociales y familias para aprovechar alimentos aptos para consumo y promover una alimentación saludable.

Este repositorio contiene el **backend (API REST)** desarrollado con Spring Boot y Gradle. Sus módulos de cuentas, perfiles, catálogos, inventarios, recetas, donaciones, solicitudes y entregas usan PostgreSQL; la base de producción está alojada en Neon. Las colas FIFO se reconstruyen a partir de datos persistidos y no sustituyen a la base de datos.

> Para el contrato vigente de rutas, roles, cuerpos JSON, relaciones de perfiles y flujos del frontend, consulta [FRONTEND_API.md](FRONTEND_API.md). Esa guía refleja la implementación actual; algunos ejemplos y secciones históricas de este README pueden no estar actualizados.

## Integrantes

- Jaime Iván Sánchez Romero - sanchezrjaimei@gmail.com
- Carolina Reyes Pitones - reypit16@gmail.comS
## Tecnologías

- Java 17
- Spring Boot 4.1.2
- Gradle
- PostgreSQL en Neon (comprobación de conexión)
- Postman (para probar los endpoints)
## Requisitos

- JDK 17
- Una base de datos PostgreSQL en Neon y sus datos de conexión
- Postman
## Configuración

1. Clona el repositorio.
2. Copia `.env.example` a `.env`.
3. En Neon, copia los datos de conexión de tu proyecto y configúralos en `.env`. Reemplaza los valores de ejemplo por los tuyos. La URL JDBC debe incluir `sslmode=require`:
```properties
DB_URL=jdbc:postgresql://<host-neon>/<base-de-datos>?sslmode=require
DB_USER=<usuario-de-neon>
DB_PASSWORD=<contraseña-de-neon>
JWT_SECRET=escribe-una-clave-larga-de-al-menos-32-caracteres
FRONTEND_URL=
CORS_ORIGENES=http://localhost:*
```

`CORS_ORIGENES` indica qué sitios frontend pueden llamar a la API desde el navegador. Para desplegar el backend en Render, agrega esta variable en **Render → servicio backend → Environment** con el origen público de tu frontend, por ejemplo `https://mi-frontend.onrender.com` (sin ruta ni `/` al final). Puedes separar varios orígenes con comas. Si solo configuras el sitio publicado, `localhost` dejará de estar permitido en ese despliegue. `FRONTEND_URL` es una variable aparte y no configura CORS. El archivo `.env` está ignorado por Git; no subas credenciales reales al repositorio. No necesitas instalar PostgreSQL localmente si utilizas la instancia de Neon.

## Cómo ejecutar

En Windows:

```powershell
.\gradlew.bat bootRun
```

En macOS/Linux:

```bash
./gradlew bootRun
```

La API queda disponible en `http://localhost:8080`.

## Probar con Postman

Para cada endpoint:

1. Crea una petición nueva y selecciona el método HTTP indicado.
2. Usa `http://localhost:8080` como base de la URL. Por ejemplo: `http://localhost:8080/api/requests`.
3. Para enviar un body, abre **Body → raw** y selecciona **JSON** en el selector de formato.
4. Postman debe enviar el encabezado `Content-Type: application/json` (normalmente lo agrega al seleccionar JSON).
5. Copia el ejemplo JSON indicado para ese endpoint. Las rutas `GET` y `DELETE`, así como `POST /api/requests/serve`, `POST /api/deliveries/{id}/complete` y `POST /api/organizaciones/validar`, no requieren body.
6. Las rutas protegidas requieren el token del rol indicado; envíalo como `Authorization: Bearer <token>`.

### Colección de Postman

El repositorio incluye la colección lista para importar en `Postman/NutriCom.postman_collection.json` (formato v2.1), con una carpeta por módulo.

1. En Postman, selecciona **Import** y elige el archivo de la colección.
2. La colección usa la variable `Url`, que ya tiene el valor `http://localhost:8080/api`. Si tu API corre en otro puerto, cámbiala en la pestaña **Variables** de la colección.
3. Ejecuta la aplicación y envía las peticiones de cada carpeta.
### Comprobar la API y la conexión a Neon

| Método | Ruta | Respuesta esperada |
|---|---|---|
| `GET` | `/api/health` | `200 OK` |
| `GET` | `/api/health/db` | `200` si la conexión a PostgreSQL en Neon funciona |

### Usuarios — `/api/usuarios`

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/usuarios` | — | `200` con la lista |
| `GET` | `/api/usuarios/{id}` | — | `200` con el usuario o `404` si no existe |
| `POST` | `/api/usuarios` | JSON de creación | `201` con el usuario creado |
| `PUT` | `/api/usuarios/{id}` | Datos completos de la cuenta; `password` opcional | `200` con el usuario o `404` si no existe |
| `DELETE` | `/api/usuarios/{id}` | — | `200` con mensaje o `404` si no existe |

Estas rutas requieren un token de administrador. Los usuarios se leen y guardan en PostgreSQL; al crearlos se asigna `beneficiario` por defecto o se puede indicar `rol` (`beneficiario`, `comercio`, `organizacion` o `admin`). El rol debe existir y estar activo en `roles`. El correo se guarda en minúsculas y debe ser único. Si un usuario tiene registros relacionados, la base impide borrarlo y la API responde `409`.

`PUT /api/usuarios/{id}` reemplaza los datos de la cuenta, por lo que requiere `nombreUsuario`, `correo` y `estado`. `telefono` y `rol` conservan la validación y el comportamiento actuales. `password` puede omitirse o enviarse como `""` para conservar la contraseña; si se envía una nueva, debe tener entre 6 y 72 caracteres y se almacena con BCrypt. No envíes `contrasenaHash`; la API no expone el hash en sus respuestas.

Ejemplo para `POST /api/usuarios`:

```json
{
  "nombreUsuario": "maria",
  "correo": "maria@example.com",
  "password": "Prueba2026",
  "telefono": "555-1234",
  "estado": "activo",
  "rol": "beneficiario"
}
```

Ejemplo para `PUT /api/usuarios/{id}` sin cambiar la contraseña:

```json
{
  "nombreUsuario": "maria",
  "correo": "maria@example.com",
  "telefono": "555-9876",
  "estado": "activo",
  "rol": "beneficiario"
}
```

El backend cifra `password` con BCrypt; nunca envíes ni recibas el hash directamente. En la actualización `PUT` se envían los mismos campos y la contraseña nueva. Para registro público, usa `/api/auth/registro`, que limita los roles registrables (`beneficiario`, `comercio`, `organizacion`) y también cifra la contraseña.

El registro público permite dos flujos:

1. **Cuenta básica:** envía `name`, `email`, `password` y opcionalmente `role`. Se crea solo la cuenta; si no se manda `role`, queda como `beneficiario`. El perfil se puede completar después con el endpoint del rol.
2. **Cuenta y perfil en una operación:** además de los campos de cuenta, envía exactamente un objeto `beneficiario`, `comercio` u `organizacion` que corresponda al rol. La cuenta y el perfil se guardan en una transacción: si falla el perfil, tampoco queda creada la cuenta.

Ejemplo de registro completo de beneficiario:

```json
{
  "name": "Ana Torres",
  "email": "ana@example.com",
  "password": "Prueba2026",
  "role": "beneficiario",
  "beneficiario": {
    "numeroIntegrantes": 4,
    "colonia": "Centro",
    "calle": "Reforma",
    "numero": "25"
  }
}
```

Para registrar comercio, usa `"role": "comercio"` y `"comercio": { "nombreComercial": "Abarrotes Ana", "tipoComercio": "Abarrotes" }`. Para organización, usa `"role": "organizacion"` y `"organizacion": { "nombreOrganizacion": "Comedor Ana", "tipoOrganizacion": "Comedor comunitario", "responsable": "Ana Torres" }`; la organización queda en estado pendiente de validación.

También se puede crear una cuenta básica y asignarle un rol después. Un administrador puede usar `PATCH /api/usuarios/{id}/rol` con `{"rol":"comercio"}` (también admite `beneficiario`, `organizacion` o `admin`). Por seguridad, solo admin puede hacerlo y solo si la cuenta aún no tiene un perfil enlazado. Después de asignar el rol, el usuario inicia sesión de nuevo y completa su perfil con `POST /api/beneficiarios`, `POST /api/commerces` o `POST /api/organizaciones`. El cambio de rol no crea el perfil.

### Organizaciones — `/api/organizaciones`

El usuario es la cuenta común de autenticación (`usuarios`), y `roles` indica sus permisos. Organización es un perfil adicional en `organizaciones`, vinculado a esa cuenta con `id_usuario`; no es otra cuenta. `GET /api/organizaciones` pasa por `OrganizationService.listarActivas()` y `OrganizationRepository.listarPorEstado("activo")`, que ejecuta un `SELECT` en SQL. Para `/api/organizaciones/mia`, se toma el id del usuario desde el token y se busca su perfil por `id_usuario`. El flujo de usuarios es similar: controlador → `UserService` → `UsuarioRepository` → SQL de `usuarios` unido a `roles`.

El perfil de comercio y el de beneficiario también se guardan en PostgreSQL. Las solicitudes y entregas se guardan en PostgreSQL y están vinculadas con el beneficiario y la organización correspondientes.

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/organizaciones` | — | `200` con las organizaciones activas |
| `GET` | `/api/organizaciones/{id}` | — | `200` con la organización activa o `404` |
| `POST` | `/api/organizaciones` | JSON de creación | `201`; la organización queda pendiente de validación |
| `GET` | `/api/organizaciones/pendientes` | — | `200` con las organizaciones pendientes |
| `POST` | `/api/organizaciones/validar` | — | `200` con la siguiente organización validada o `404` si no hay pendientes |

Ejemplo para `POST /api/organizaciones`:

```json
{
  "nombreOrg": "Comedor Comunitario",
  "tipoOrg": "Comedor comunitario",
  "responsable": "María López",
  "telefonoOrg": "555-1234",
  "correoOrg": "contacto@example.org",
  "calleOrg": "Reforma",
  "numeroOrg": "120",
  "idColonia": 1,
  "idUsuario": 2
}
```

### Beneficiarios — `/api/beneficiarios`

Un beneficiario puede tener una cuenta de usuario (`id_usuario`) o ser registrado sin cuenta por una organización (`id_organizacion`). El módulo consulta la vista `v_beneficiarios`, que combina los datos de cuenta con los datos del perfil. Todos los endpoints requieren autenticación; las rutas administrativas requieren el rol `admin`.

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `GET` | `/api/beneficiarios` | Admin | Lista todos los perfiles |
| `GET` | `/api/beneficiarios/{id}` | Admin | Perfil o `404` |
| `POST` | `/api/beneficiarios` | Beneficiario u organización | Crea perfil propio o registra a una persona; `201` |
| `GET` | `/api/beneficiarios/mia` | Beneficiario | Perfil asociado a la cuenta del token |
| `PUT` | `/api/beneficiarios/mia` | Beneficiario | Actualiza su perfil |
| `GET` | `/api/beneficiarios/registrados` | Organización | Lista solo los registrados por esa organización |
| `PUT` | `/api/beneficiarios/registrados/{id}` | Organización | Actualiza solo un perfil registrado por esa organización |
| `PUT` | `/api/beneficiarios/{id}` | Admin | Actualiza un perfil |
| `DELETE` | `/api/beneficiarios/{id}` | Admin | Elimina el perfil; responde `409` si tiene solicitudes relacionadas |
| `GET` | `/api/beneficiarios/catalogos` | Cualquier usuario autenticado | Tipos de preferencia y alergias disponibles |
| `GET`, `PUT` | `/api/beneficiarios/mia/preferencias` | Beneficiario | Consulta o reemplaza sus preferencias |
| `GET`, `PUT` | `/api/beneficiarios/mia/alergias` | Beneficiario | Consulta o reemplaza sus alergias |
| `GET`, `PUT` | `/api/beneficiarios/registrados/{id}/preferencias` | Organización propietaria | Consulta o reemplaza preferencias de su registrado |
| `GET`, `PUT` | `/api/beneficiarios/registrados/{id}/alergias` | Organización propietaria | Consulta o reemplaza alergias de su registrado |
| `GET`, `PUT` | `/api/beneficiarios/{id}/preferencias` | Admin | Consulta o reemplaza preferencias |
| `GET`, `PUT` | `/api/beneficiarios/{id}/alergias` | Admin | Consulta o reemplaza alergias |

El body usa `numeroIntegrantes` (obligatorio y mayor que cero), y puede incluir `idColonia`, `colonia`, `calle`, `numero` y `direccion`. Para que una organización registre a una persona sin cuenta también debe enviar `nombre`; `apellido`, `apellidoMaterno`, `telefono` y `correo` son opcionales. En la creación de perfil de una cuenta beneficiaria, el `id_usuario` se obtiene del token; al registrar personas, el `id_organizacion` también se obtiene del token. No se aceptan estos identificadores desde el body. Si se envía `idColonia`, debe existir en `colonias`.

Ejemplo de registro por una organización:

```json
{
  "nombre": "Laura",
  "apellido": "Méndez",
  "apellidoMaterno": "Ruiz",
  "telefono": "555-1234",
  "correo": "laura@example.com",
  "numeroIntegrantes": 4,
  "idColonia": 1,
  "colonia": "Centro",
  "calle": "Reforma",
  "numero": "25",
  "direccion": "Reforma 25, Centro"
}
```

Las preferencias usan tipos existentes en `tipos_preferencia`; se envían con `idTipoPreferencia`, y opcionalmente `descripcion` y `observaciones`. Las alergias usan IDs existentes en `alergias`. Las peticiones `PUT` reemplazan la lista completa; enviar una lista vacía la limpia. Ejemplos:

```json
{
  "preferencias": [
    {
      "idTipoPreferencia": 1,
      "descripcion": "Evita alimentos muy condimentados",
      "observaciones": "Preferencia familiar"
    }
  ]
}
```

```json
{
  "alergias": [1, 3]
}
```

### Solicitudes de apoyo — `/api/requests`

El beneficiario crea solicitudes con su cuenta autenticada. El backend obtiene su `id_beneficiario` desde el perfil vinculado al usuario; no se acepta ese ID ni el ID de la organización en el body. Cada solicitud debe incluir alimentos existentes en `alimentos`; sus cantidades se guardan en `solicitud_alimentos`. Si no se especifica `numeroIntegrantes`, se usa el valor del perfil del beneficiario.

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `GET` | `/api/requests` | Admin u organización | Solicitudes pendientes sin asignar |
| `GET` | `/api/requests/mine` | Beneficiario | Solicitudes propias |
| `GET` | `/api/requests/served` | Admin u organización | Solicitudes asignadas; la organización ve solo las suyas |
| `GET` | `/api/requests/{id}` | Admin, organización propietaria o beneficiario propietario | Solicitud con sus alimentos |
| `POST` | `/api/requests` | Beneficiario | Crea una solicitud; `201` |
| `POST` | `/api/requests/serve` | Organización activa | Asigna la solicitud pendiente más antigua y crea una entrega pendiente |
| `PUT` | `/api/requests/{id}` | Admin o beneficiario propietario | Reemplaza datos y lista de alimentos; solo mientras esté pendiente |
| `DELETE` | `/api/requests/{id}` | Admin o beneficiario propietario | Elimina la solicitud pendiente y sus alimentos |

Ejemplo para `POST /api/requests` o `PUT /api/requests/{id}`:

```json
{
  "fechaSolicitud": "2026-11-14",
  "motivo": "Apoyo con despensa para una familia",
  "numeroIntegrantes": 5,
  "prioridad": "alta",
  "alimentos": [
    { "idAlimento": 1, "cantidad": 5 },
    { "idAlimento": 2, "cantidad": 2 }
  ]
}
```

La fecha usa el formato `AAAA-MM-DD`; puede omitirse al crear. `motivo` y al menos un alimento son obligatorios. Los IDs de alimento deben existir y no pueden repetirse en la misma lista. Una solicitud asignada ya no puede modificarse ni eliminarse.

### Entregas — `/api/deliveries`

La organización no crea entregas manualmente: al ejecutar `POST /api/requests/serve`, el backend bloquea y asigna la solicitud pendiente más antigua en una transacción, y crea su entrega asociada. Así se evita que dos organizaciones asignen simultáneamente la misma solicitud. La organización autenticada solo puede ver y actualizar sus entregas; los administradores pueden consultar todas.

| Método | Ruta | Acceso | Respuesta |
|---|---|---|---|
| `GET` | `/api/deliveries` | Admin | Todas las entregas |
| `GET` | `/api/deliveries/mine` | Organización | Entregas de su organización |
| `GET` | `/api/deliveries/{id}` | Admin u organización propietaria | Entrega con beneficiario y organización |
| `PUT` | `/api/deliveries/{id}` | Admin u organización propietaria | Actualiza fecha, responsable u observaciones mientras está pendiente |
| `POST` | `/api/deliveries/{id}/complete` | Admin u organización propietaria | Marca la entrega como `entregada` y la solicitud como `atendida` |

Ejemplo para `PUT /api/deliveries/{id}`:

```json
{
  "fechaEntrega": "2026-11-15",
  "responsable": "María López",
  "observaciones": "Entrega coordinada"
}
```

### Donaciones — `/api/donations`

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/donations` | — | `200` con la lista |
| `GET` | `/api/donations/{id}` | — | `200` con la donación o `404` |
| `GET` | `/api/donations/organization/{idOrganizacion}` | — | `200` con donaciones de esa organización |
| `POST` | `/api/donations` | JSON de creación | `201`; cantidad e IDs deben ser mayores que cero |
| `PUT` | `/api/donations/{id}` | JSON con los datos actualizados | `200` con la donación, `400` por datos inválidos o `404` |
| `DELETE` | `/api/donations/{id}` | — | `200` con mensaje o `404` si no existe |

Ejemplo para `POST /api/donations` o `PUT /api/donations/{id}`:

```json
{
  "fechaDonacion": "2026-11-14",
  "cantidadTotal": 20,
  "estado": "pendiente",
  "observaciones": "Frutas y verduras en buen estado",
  "idComercio": 1,
  "idOrganizacion": 1
}
```

La fecha debe usar el formato `AAAA-MM-DD`; puede omitirse al crear. `cantidadTotal`, `idComercio` e `idOrganizacion` deben ser mayores que cero.

### Comercios — `/api/commerces`

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/commerces` | — | `200` con la lista |
| `GET` | `/api/commerces/{id}` | — | `200` con el comercio o `404` |
| `GET` | `/api/commerces/{id}/donations` | — | `200` con las donaciones del comercio o `404` si el comercio no existe |
| `POST` | `/api/commerces` | JSON de creación | `201` con el comercio creado o `400` por datos inválidos |
| `PUT` | `/api/commerces/{id}` | JSON con los datos actualizados | `200` con el comercio, `400` por datos inválidos o `404` |
| `DELETE` | `/api/commerces/{id}` | — | `200` con mensaje o `404` si no existe |

Ejemplo para `POST /api/commerces` o `PUT /api/commerces/{id}`:

```json
{
  "nombreComercio": "Tienda Lupita",
  "razonSocial": "Lupita S.A. de C.V.",
  "tipoComercio": "Tienda de abarrotes",
  "telefonoComercio": "2221112233",
  "correoComercio": "lupita@correo.com",
  "calleComercio": "Allende",
  "numeroComercio": "9",
  "idColonia": 1,
  "idUsuario": 3
}
```

`nombreComercio` y `tipoComercio` son obligatorios y `telefonoComercio` debe tener exactamente 10 dígitos.

### Alimentos — `/api/foods`

| Método | Ruta | Body | Respuesta |
|---|---|---|---|
| `GET` | `/api/foods` | — | `200` con la lista |
| `GET` | `/api/foods/{id}` | — | `200` con el alimento o `404` |
| `POST` | `/api/foods` | JSON de creación | `201`; `nombreAlimento` es obligatorio |
| `PUT` | `/api/foods/{id}` | JSON con los datos actualizados | `200` con el alimento, `400` o `404` |
| `DELETE` | `/api/foods/{id}` | — | `200` con mensaje o `404` si no existe |

Ejemplo para `POST /api/foods` o `PUT /api/foods/{id}`:

```json
{
  "nombreAlimento": "Arroz",
  "descripcion": "Cereal en grano",
  "unidadMedida": "kg",
  "caloriasPorPorcion": 205,
  "proteinas": 4.3,
  "carbohidratos": 45,
  "grasas": 0.4,
  "estado": "activo"
}
```

## Flujo de prueba sugerido

**Solicitudes y entregas**

1. Inicia sesión con un usuario de rol `beneficiario` que tenga perfil y guarda su token en Postman.
2. Crea una solicitud con `POST /api/requests`, incluyendo IDs de alimentos existentes; revisa las solicitudes con `GET /api/requests/mine`.
3. Inicia sesión con una organización activa y guarda su token.
4. Consulta las solicitudes pendientes con `GET /api/requests` y ejecuta `POST /api/requests/serve`. La solicitud queda asignada a esa organización y se crea automáticamente una entrega pendiente.
5. Consulta `GET /api/deliveries/mine`, agrega responsable/fecha con `PUT /api/deliveries/{id}` y confirma la entrega con `POST /api/deliveries/{id}/complete`.
6. El beneficiario puede verificar el estado actualizado en `GET /api/requests/mine`.
   **Organizaciones (cola de validación)**

1. Ejecuta `GET /api/organizaciones/pendientes` para ver las solicitudes de registro pendientes.
2. Ejecuta `POST /api/organizaciones/validar` sin body para validar la primera.
3. Ejecuta `GET /api/organizaciones` para consultar las organizaciones activas.
   **Comercios y donaciones (módulos relacionados)**

1. Ejecuta `GET /api/commerces` para ver los tres comercios de ejemplo.
2. Ejecuta `GET /api/commerces/1/donations` para ver las donaciones del Mercado Hidalgo.
3. Registra una donación con `POST /api/donations` usando `"idComercio": 1`.
4. Vuelve a ejecutar `GET /api/commerces/1/donations`: la nueva donación aparece en la lista.
   **Persistencia**

   Los módulos de negocio actuales guardan sus datos en PostgreSQL. Las estructuras FIFO se usan para procesar elementos pendientes y se reconstruyen desde la base; no son el almacenamiento de los registros.

## Estructuras de datos

Las estructuras se encuentran en `src/main/java/com/example/nutricom/structures/`. Los servicios exponen sus datos como listas de Java para responder en JSON.

| Estructura | Uso |
|---|---|
| `Queue` | Procesamiento FIFO de organizaciones pendientes y reclamos de donaciones, reconstruido desde PostgreSQL |

## Estructura del proyecto

```text
src/main/java/com/example/nutricom/
├── controllers/   # endpoints REST
├── services/      # lógica de negocio
├── repositories/  # consultas SQL para usuarios, organizaciones, beneficiarios, solicitudes y entregas
├── models/        # modelos del sistema
├── dto/           # datos recibidos en los bodies JSON
└── structures/    # Node, SinglyLinkedList y Queue
```

La colección de Postman está en `Postman/NutriCom.postman_collection.json`.

## Convenciones de trabajo

- Ramas: `main`, `develop` y ramas de trabajo `feature/...`, `fix/...` o `docs/...`.
- Commits con el formato `tipo: descripción`, por ejemplo: `feat: agrega módulo de solicitudes`.
- Cada cambio se integra mediante un Pull Request aprobado por otro integrante del equipo.