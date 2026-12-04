# Guía de integración del frontend con NutriCom API

Referencia práctica del contrato HTTP que implementa actualmente este backend. Está dirigida al frontend y a quien necesite entender cómo se relacionan las cuentas, los perfiles y los datos de PostgreSQL/Neon.

> **Fuente del contrato:** controladores, DTOs, servicios y repositorios actuales. La colección `Postman/NutriCom.postman_collection.json` contiene peticiones de ejemplo, pero incluye datos de prueba e IDs que pueden no existir en otra base. Esta guía describe el comportamiento del código; no implica que cada flujo se haya vuelto a probar contra producción en esta sesión.

## 1. Direcciones y configuración

La API tiene el prefijo `/api`.

| Entorno | Base URL |
|---|---|
| Local | `http://localhost:8080/api` |
| Render configurado en la colección Postman | `https://nutricom-backend.onrender.com/api` |

La URL pública puede cambiar si cambia el servicio de Render. En el frontend conviene guardar la base URL en una variable de entorno, por ejemplo `VITE_API_URL`, `NEXT_PUBLIC_API_URL` o la equivalente del framework. No concatenes `/api` dos veces.

Variables que usa el backend:

| Variable | Uso |
|---|---|
| `DB_URL` | URL JDBC de PostgreSQL; Neon requiere `?sslmode=require`. |
| `DB_USER`, `DB_PASSWORD` | Credenciales de la base. |
| `JWT_SECRET` | Clave privada de firma JWT; usa una clave aleatoria de al menos 32 caracteres. |
| `JWT_EXPIRACION_HORAS` | Duración del token; por defecto, 8 horas. |
| `CORS_ORIGENES` | Orígenes web permitidos, separados por comas. En producción, agrega el dominio del frontend sin ruta ni `/` final. |
| `PORT` | Puerto HTTP; por defecto, 8080. Render suele proporcionar este valor. |

`FRONTEND_URL` no configura CORS; la variable relevante para CORS es `CORS_ORIGENES`. Nunca incluyas credenciales de Neon ni `JWT_SECRET` en el bundle del frontend. El archivo `.env.example` contiene valores ilustrativos, no credenciales reales.

Para ejecutar localmente: configura `.env` con esos valores y ejecuta `.\gradlew.bat bootRun` desde Windows. El proyecto utiliza Java 17, Spring Boot, Gradle, PostgreSQL y `JdbcTemplate`.

## 2. Autenticación, roles y perfiles

### Inicio de sesión

`POST /auth/login` recibe `email` y `password`. Si se envía `role`, debe coincidir con el rol de la cuenta; no sirve para cambiarlo.

```json
{
  "email": "persona@example.com",
  "password": "una-clave-segura"
}
```

Respuesta habitual:

```json
{
  "token": "<jwt>",
  "user": {
    "id": 12,
    "name": "Persona",
    "email": "persona@example.com",
    "role": "beneficiario",
    "roles": ["beneficiario"]
  }
}
```

Para cada llamada protegida, envía:

```http
Authorization: Bearer <jwt>
Content-Type: application/json
```

El backend valida el token y su vencimiento. El rol viene como claim del token. Si un administrador cambia el rol de una cuenta, vuelve a iniciar sesión para obtener un token con el rol actualizado. `GET /auth/yo` devuelve los datos actuales de la cuenta, pero no cambia las claims del token ya emitido.

### Roles y separación de datos

Los roles disponibles son `admin`, `comercio`, `organizacion` y `beneficiario`. No existe un rol neutral `usuario`. Si se omite `role` durante el registro, el backend asigna `beneficiario`.

La cuenta de `usuarios` sirve para autenticación, estado y rol. Los datos específicos están en perfiles separados, vinculados a la cuenta por `id_usuario`:

- Una cuenta con rol `beneficiario` puede tener un perfil en `beneficiarios`.
- Una cuenta con rol `comercio` puede tener un perfil en `comercios`.
- Una cuenta con rol `organizacion` puede tener un perfil en `organizaciones`.
- El perfil de una organización nueva queda `pendiente` de validación.
- Una organización también puede registrar beneficiarios sin cuenta propia; esos perfiles se vinculan a la organización y pueden tener `id_usuario` nulo.

**Tener rol no crea automáticamente un perfil.** Los endpoints de registro permiten crear solo la cuenta o crear la cuenta y su perfil correspondiente dentro de una transacción. También se puede crear el perfil después con el endpoint específico. Sin perfil, las operaciones que lo necesitan responden `404` indicando que la cuenta no tiene ese perfil.

### Registro público

`POST /auth/registro` es público y responde `201`. El registro público permite los roles `beneficiario`, `comercio` y `organizacion`; no permite crear un administrador.

Solo cuenta, sin perfil:

```json
{
  "name": "Persona",
  "email": "persona@example.com",
  "password": "una-clave-segura",
  "role": "beneficiario"
}
```

Cuenta y perfil de beneficiario en una operación:

```json
{
  "name": "Persona",
  "email": "persona@example.com",
  "password": "una-clave-segura",
  "role": "beneficiario",
  "beneficiario": {
    "nombre": "Persona",
    "apellido": "Ejemplo",
    "apellidoMaterno": "López",
    "numeroIntegrantes": 4,
    "telefono": "5551234567",
    "correo": "persona@example.com",
    "idColonia": 1,
    "calle": "Hidalgo",
    "numero": "10"
  }
}
```

Cuenta y perfil de comercio:

```json
{
  "name": "Comercio Ejemplo",
  "email": "comercio@example.com",
  "password": "una-clave-segura",
  "role": "comercio",
  "comercio": {
    "nombreComercial": "Abarrotes Ejemplo",
    "razonSocial": "Abarrotes Ejemplo S.A.",
    "tipoComercio": "Abarrotes",
    "direccion": "Hidalgo 10",
    "colonia": "Centro"
  }
}
```

Cuenta y perfil de organización:

```json
{
  "name": "Organización Ejemplo",
  "email": "organizacion@example.com",
  "password": "una-clave-segura",
  "role": "organizacion",
  "organizacion": {
    "nombreOrganizacion": "Comedor Ejemplo",
    "tipoOrganizacion": "Comedor comunitario",
    "responsable": "Persona responsable",
    "direccion": "Hidalgo 10"
  }
}
```

No envíes más de un objeto de perfil, ni un perfil que no corresponda al rol. El nombre/email de cuenta usan las claves inglesas `name`, `email`, `password`, `role`; los campos del perfil usan las claves camelCase en español mostradas arriba. El correo se normaliza a minúsculas. La contraseña debe tener al menos 6 caracteres.

### Administrar cuentas

Los endpoints de `/usuarios` son para administración de cuentas, no para crear los perfiles de beneficiario/comercio/organización. `POST /usuarios` puede crear una cuenta (incluido un administrador) y no crea un perfil. `PATCH /usuarios/{id}/rol` cambia el rol solo si la cuenta todavía no tiene perfil; cambiar el rol no crea un perfil. `PUT /usuarios/{id}` actualiza la cuenta completa (no es un PATCH parcial). `password` es opcional: si se omite o se envía como cadena vacía, se conserva la contraseña actual; si se envía una nueva, debe tener entre 6 y 72 caracteres.

## 3. Contratos y rutas

En las tablas, `Autenticado` significa cualquier rol con un JWT válido. La autenticación se aplica globalmente a `/api/**`, salvo las rutas públicas de login, registro y health. La columna de acceso indica restricciones adicionales por rol.

### Salud

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /health` | Público | `200`, texto `OK`. |
| `GET /health/db` | Público | `200`, texto `Database OK` si PostgreSQL responde a `SELECT 1`. Un fallo de conexión impide esa respuesta. |

### Autenticación — `/auth`

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `POST /auth/registro` | Público | Registro descrito arriba; `201` con `{id, name, email, role, roles}`. |
| `POST /auth/login` | Público | `{email, password, role?}`; `200` con `{token, user}`. |
| `GET /auth/yo` | Autenticado | Datos actuales de la cuenta del token: `{id, name, email, role, roles}`. |

### Usuarios — `/usuarios`

Todas estas rutas requieren `admin`.

| Método y ruta | Body / resultado |
|---|---|
| `GET /usuarios` | Lista de cuentas. |
| `GET /usuarios/{id}` | Una cuenta; `404` si no existe. |
| `POST /usuarios` | Crea cuenta; `201`. |
| `PUT /usuarios/{id}` | Actualiza cuenta; `200`. Envía todos los campos de la cuenta; `password` es opcional y, si no está vacío, debe tener entre 6 y 72 caracteres. |
| `PATCH /usuarios/{id}/rol` | Body `{"rol":"comercio"}`; actualiza el rol si no existe perfil asociado. `409` si ya tiene perfil. |
| `DELETE /usuarios/{id}` | Elimina cuenta; `409` si hay registros relacionados. |

Body para `POST` (la contraseña es obligatoria):

```json
{
  "nombreUsuario": "Persona",
  "correo": "persona@example.com",
  "password": "una-clave-segura",
  "telefono": "5551234567",
  "estado": "activo",
  "rol": "beneficiario"
}
```

Para `PUT`, envía los campos de la cuenta pero puedes omitir `password` o enviarlo como `""` para conservar la contraseña actual. Incluye una contraseña de 6 a 72 caracteres solo cuando quieras cambiarla. El campo `contrasenaHash` no forma parte del contrato ni debe enviarse.

`estado` es obligatorio para ambos DTO. `rol` puede omitirse al crear y entonces usa `beneficiario`; al actualizar, si se omite, conserva el rol existente. La contraseña se guarda como hash BCrypt al crear la cuenta o cuando se cambia. La respuesta no expone el hash.

### Beneficiarios — `/beneficiarios`

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /beneficiarios/catalogos` | Autenticado | Devuelve `{tiposPreferencia, alergias}` para llenar formularios. |
| `GET /beneficiarios` | `admin` | Lista beneficiarios. |
| `GET /beneficiarios/{id}` | `admin` | Perfil por ID. |
| `PUT /beneficiarios/{id}` | `admin` | Actualiza el perfil por ID. |
| `POST /beneficiarios` | `beneficiario` o `organizacion` | Crea el perfil propio o registra a una persona en la organización del token; `201`. |
| `PUT /beneficiarios/mia` | `beneficiario` | Actualiza el perfil asociado a la cuenta. |
| `GET /beneficiarios/mia` | `beneficiario` | Obtiene el propio perfil. |
| `GET /beneficiarios/mia/preferencias` | `beneficiario` | Lista preferencias actuales. |
| `PUT /beneficiarios/mia/preferencias` | `beneficiario` | Reemplaza la lista completa de preferencias. |
| `GET /beneficiarios/mia/alergias` | `beneficiario` | Lista alergias actuales. |
| `PUT /beneficiarios/mia/alergias` | `beneficiario` | Reemplaza la lista completa de alergias. |
| `GET /beneficiarios/registrados` | `organizacion` | Lista beneficiarios registrados por la organización del token. |
| `PUT /beneficiarios/registrados/{id}` | `organizacion` | Actualiza un perfil perteneciente a esa organización. |
| `GET /beneficiarios/registrados/{id}/preferencias` | `organizacion` | Consulta preferencias del perfil registrado por esa organización. |
| `PUT /beneficiarios/registrados/{id}/preferencias` | `organizacion` | Reemplaza sus preferencias. |
| `GET /beneficiarios/registrados/{id}/alergias` | `organizacion` | Consulta alergias del perfil registrado por esa organización. |
| `PUT /beneficiarios/registrados/{id}/alergias` | `organizacion` | Reemplaza sus alergias. |
| `GET /beneficiarios/{id}/preferencias` | `admin` | Consulta preferencias por ID de beneficiario. |
| `PUT /beneficiarios/{id}/preferencias` | `admin` | Reemplaza preferencias por ID. |
| `GET /beneficiarios/{id}/alergias` | `admin` | Consulta alergias por ID de beneficiario. |
| `PUT /beneficiarios/{id}/alergias` | `admin` | Reemplaza alergias por ID. |
| `DELETE /beneficiarios/{id}` | `admin` | Elimina perfil; `409` si tiene solicitudes relacionadas. |

El body del perfil usa `nombre`, `apellido`, `apellidoMaterno`, `telefono`, `correo`, `numeroIntegrantes`, `idColonia`, `colonia`, `calle`, `numero` y `direccion`. `numeroIntegrantes` es obligatorio y positivo. Al registrar una persona para sí misma, su cuenta se toma del token. Al registrarla una organización, el perfil se asocia a la organización del token y el nombre es obligatorio; no se crea una cuenta de acceso para esa persona.

Las rutas de reemplazo son PUT: la lista enviada sustituye la anterior, no agrega elementos. Para preferencias:

```json
{
  "preferencias": [
    {
      "idTipoPreferencia": 1,
      "descripcion": "Sin picante",
      "observaciones": ""
    }
  ]
}
```

Para alergias:

```json
{
  "alergias": [1, 3]
}
```

Envía `{"preferencias":[]}` o `{"alergias":[]}` para limpiar la lista. Usa IDs que provengan de `GET /beneficiarios/catalogos`.

### Organizaciones — `/organizaciones`

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /organizaciones` | Autenticado | Lista organizaciones activas. |
| `GET /organizaciones/{id}` | Autenticado | Organización por ID. |
| `POST /organizaciones` | `organizacion` | Crea el perfil de la cuenta; estado inicial pendiente; `201`. |
| `GET /organizaciones/mia` | `organizacion` | Obtiene el perfil asociado a la cuenta. |
| `PUT /organizaciones/mia` | `organizacion` | Actualiza su perfil. |
| `GET /organizaciones/todas` | `admin` | Lista organizaciones sin filtrar por estado. |
| `GET /organizaciones/pendientes` | `admin` | Lista las pendientes en orden FIFO. |
| `POST /organizaciones/validar` | `admin` | Sin body. Activa la siguiente pendiente de la cola; `404` si no hay. |
| `PUT /organizaciones/{id}/estado` | `admin` | Body `{"estado":"activo"}` o `{"estado":"rechazado"}`; solo se puede cambiar si está pendiente. |

El body de creación/edición usa `nombreOrganizacion` (obligatorio), `tipoOrganizacion`, `responsable` y `direccion`. El estado inicial no se envía desde el cliente. Tener el perfil no significa que la organización ya pueda atender solicitudes o reclamar donaciones: debe estar `activo`.

### Comercios — `/commerces`

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /commerces` | Autenticado | Lista comercios. |
| `GET /commerces/{id}` | Autenticado | Comercio por ID. |
| `GET /commerces/{id}/donations` | Autenticado | Donaciones del comercio. |
| `POST /commerces` | `comercio` | Crea el perfil para la cuenta del token; `201`. |
| `GET /commerces/mine` | `comercio` | Obtiene el perfil del token. |
| `PUT /commerces/mine` | `comercio` | Actualiza el perfil propio. |
| `DELETE /commerces/{id}` | `admin` | Elimina comercio; `409` si tiene donaciones vinculadas. |

Body de comercio: `nombreComercial` (obligatorio), `razonSocial`, `tipoComercio`, `direccion` y `colonia`. No envíes `idUsuario` ni `idComercio`: el backend obtiene el dueño de la sesión. La cuenta solo puede tener un perfil de comercio.

### Categorías, unidades y alimentos

Las consultas de catálogo requieren autenticación, aunque no estén limitadas a un rol específico.

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /categories` | Autenticado | Lista categorías (incluye el total de alimentos según el modelo devuelto). |
| `GET /categories/{id}` | Autenticado | Categoría por ID. |
| `POST /categories` | `admin` | Crea categoría; `201`. |
| `PUT /categories/{id}` | `admin` | Actualiza categoría. |
| `DELETE /categories/{id}` | `admin` | Elimina categoría; `409` si tiene alimentos. |
| `GET /units` | Autenticado | Lista unidades de medida. Solo lectura en esta API. |
| `GET /foods` | Autenticado | Lista alimentos; acepta `?estado=activo` o `?idCategoria={id}`. |
| `GET /foods/{id}` | Autenticado | Alimento por ID. |
| `POST /foods` | `admin` | Crea alimento; `201`. |
| `PUT /foods/{id}` | `admin` | Actualiza alimento. |
| `DELETE /foods/{id}` | `admin` | Elimina alimento; `409` si ya se usa en otro registro. Es preferible marcarlo inactivo. |

Categoría:

```json
{
  "nombreCategoria": "Cereales",
  "descripcion": "Granos y derivados",
  "estado": "activo"
}
```

Alimento:

```json
{
  "nombreAlimento": "Arroz",
  "descripcion": "Arroz en grano",
  "idCategoria": 1,
  "idUnidad": 1,
  "caloriasPorcion": 205,
  "proteinas": 4.3,
  "carbohidratos": 45,
  "grasas": 0.4,
  "estado": "activo"
}
```

`idCategoria` e `idUnidad` deben existir. Las categorías y alimentos aceptan estado `activo` o `inactivo`; al crear, si se omite estado, se usa `activo`. Al actualizar un alimento o categoría, omitirlo conserva el estado. Si se envía `idCategoria` en la consulta de alimentos y la categoría no existe, la API responde `404`.

### Recetas — `/recipes`

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /recipes` | Autenticado | Lista recetas. |
| `GET /recipes/{id}` | Autenticado | Receta por ID. |
| `GET /recipes/{id}/ingredients` | Autenticado | Ingredientes de la receta. |
| `GET /recipes/recommended` | `beneficiario` | Recomendaciones calculadas para los integrantes del perfil propio. |
| `GET /recipes/recommended?presupuesto=100` | `beneficiario` | Filtra recomendaciones por presupuesto; debe ser mayor que cero. |
| `POST /recipes` | `admin` | Crea receta e ingredientes en una operación; `201`. |
| `PUT /recipes/{id}` | `admin` | Actualiza receta e ingredientes. |
| `DELETE /recipes/{id}` | `admin` | Elimina receta e ingredientes. |

Body:

```json
{
  "nombreReceta": "Arroz con verduras",
  "descripcion": "Preparación sencilla",
  "tiempoPreparacion": 30,
  "porciones": 4,
  "costoEstimado": 50,
  "propuesta": "Acompañar con agua",
  "ingredientes": [
    {
      "idAlimento": 1,
      "cantidad": 2,
      "idUnidad": 1
    },
    {
      "idAlimento": 2,
      "cantidadTexto": "al gusto"
    }
  ]
}
```

Se requiere al menos un ingrediente y un `idAlimento` existente. Cada ingrediente debe incluir `cantidad` positiva o `cantidadTexto`; `idUnidad` es opcional y, si falta, se usa la unidad del alimento. No repitas el mismo alimento dentro de la receta. Crear/actualizar receta e ingredientes es transaccional: un ingrediente inválido revierte la operación completa.

### Inventarios y lotes — `/inventories` y `/lots`

Las rutas de inventario y lotes aceptan `comercio` y `organizacion`; los registros solo son visibles/modificables por el dueño identificado mediante el token.

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /inventories/mine` | `comercio`, `organizacion` | Inventarios propios. |
| `GET /inventories/{id}` | `comercio`, `organizacion` | Inventario propio; `403` si pertenece a otro actor. |
| `GET /inventories/{id}/lots` | `comercio`, `organizacion` | Lotes del inventario propio. |
| `POST /inventories` | `comercio`, `organizacion` | Crea inventario; `201`. |
| `PUT /inventories/{id}` | `comercio`, `organizacion` | Actualiza inventario propio. |
| `DELETE /inventories/{id}` | `comercio`, `organizacion` | Elimina inventario; `409` si todavía tiene lotes. |
| `GET /lots/mine` | `comercio`, `organizacion` | Lotes propios, ordenados por fecha de caducidad. |
| `GET /lots/{id}` | `comercio`, `organizacion` | Lote propio. |
| `POST /lots` | `comercio`, `organizacion` | Crea lote en inventario propio; `201`. |
| `PUT /lots/{id}` | `comercio`, `organizacion` | Actualiza lote propio. |
| `DELETE /lots/{id}` | `comercio`, `organizacion` | Elimina lote propio; `409` si está vinculado a una donación. |

Inventario:

```json
{
  "idAlimento": 1,
  "estado": "disponible"
}
```

Estados permitidos: `disponible`, `por agotarse`, `agotado`. Al crear, el estado omitido equivale a `disponible`; al editar, si se omite, conserva el estado. La cantidad del inventario no se envía: se calcula sumando las cantidades actuales de sus lotes. Un mismo dueño no puede tener dos inventarios del mismo alimento.

Lote:

```json
{
  "idInventario": 1,
  "numeroLote": "L-001",
  "cantidadInicial": 10,
  "cantidadActual": 8,
  "fechaRecepcion": "2026-03-01",
  "fechaCaducidad": "2026-06-01",
  "fechaConsumoPref": "2026-05-15"
}
```

`idInventario` y `cantidadInicial` son obligatorios; `cantidadActual` omitida toma el valor inicial. La actual no puede exceder la inicial. Si se omite `numeroLote`, se genera uno como `L-001`. La fecha de consumo preferente no puede ser posterior a la caducidad.

### Donaciones y reclamos — `/donations`

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /donations` | `admin`, `comercio`, `organizacion` | Lista; acepta `?estado=disponible` u otro estado. |
| `GET /donations/{id}` | `admin`, `comercio`, `organizacion` | Donación por ID. |
| `GET /donations/{id}/details` | `admin`, `comercio`, `organizacion` | Detalles/alimentos de una donación. |
| `POST /donations` | `comercio` | Crea donación y detalles; `201`. |
| `PUT /donations/{id}` | `comercio` propietario | Reemplaza datos y detalles mientras esté disponible. |
| `DELETE /donations/{id}` | `comercio` propietario | Elimina donación disponible y registros dependientes. |
| `GET /donations/mine` | `comercio` | Donaciones de su comercio. |
| `GET /donations/{id}/claims` | `comercio` propietario | Reclamos de la donación en orden de llegada. |
| `POST /donations/{id}/claims/accept-next` | `comercio` propietario | Sin body. Acepta el reclamo pendiente más antiguo y asigna la donación. |
| `POST /donations/{id}/claims` | `organizacion` activa | Reclama una donación disponible; body opcional; `201`. |
| `GET /donations/claims/mine` | `organizacion` | Reclamos de la organización. |
| `GET /donations/received` | `organizacion` | Donaciones asignadas/recibidas por la organización. |
| `PUT /donations/{id}/receive` | `organizacion` asignada | Sin body. Confirma la recepción de una donación asignada. |

Body de donación:

```json
{
  "observaciones": "Recoger por la tarde",
  "detalles": [
    {
      "idAlimento": 1,
      "cantidad": 10,
      "fechaCaducidad": "2026-06-01",
      "fechaConsumoPref": "2026-05-15"
    }
  ]
}
```

Incluye al menos un detalle, cantidades positivas e IDs de alimentos existentes; no repitas el mismo alimento. El total se calcula sumando las cantidades. El comercio y la organización se obtienen del token, no del body. En solicitudes normales de donación, `idAlimento` identifica el alimento del catálogo; el endpoint no recibe `idComercio`.

El ciclo de estado de una donación es `disponible` → `asignada` → `entregada`. Una organización activa puede reclamarla (body opcional `{"observaciones":"..."}`). El comercio decide la asignación mediante `accept-next`: se acepta el reclamo FIFO y los demás quedan rechazados. La organización asignada confirma la recepción con `/receive`. Una donación asignada ya no se puede editar, borrar ni reclamar de nuevo.

### Solicitudes y entregas — `/requests` y `/deliveries`

| Método y ruta | Acceso | Body / resultado |
|---|---|---|
| `GET /requests` | `admin`, `organizacion` | Solicitudes pendientes. |
| `GET /requests/mine` | `beneficiario` | Solicitudes del perfil de beneficiario del token. |
| `GET /requests/served` | `admin`, `organizacion` | Solicitudes atendidas; organización ve las propias. |
| `GET /requests/{id}` | `admin`, `organizacion`, `beneficiario` | Solicitud; se valida propiedad/organización según rol. |
| `POST /requests` | `beneficiario` | Crea solicitud asociada al perfil propio; `201`. |
| `PUT /requests/{id}` | `admin`, `beneficiario` | Actualiza una solicitud pendiente; el beneficiario solo la propia. |
| `DELETE /requests/{id}` | `admin`, `beneficiario` | Elimina una solicitud pendiente; el beneficiario solo la propia. |
| `POST /requests/serve` | `organizacion` | Sin body. La organización activa toma la pendiente más antigua y crea una entrega. Si no hay solicitudes, devuelve `404` con `{"message":"No hay solicitudes pendientes"}`. |
| `GET /deliveries` | `admin` | Todas las entregas. |
| `GET /deliveries/mine` | `organizacion` | Entregas de la organización del token. |
| `GET /deliveries/{id}` | `admin`, `organizacion` | Entrega; la organización solo puede ver las propias. |
| `PUT /deliveries/{id}` | `admin`, organización propietaria | Actualiza fecha/responsable/observaciones mientras esté pendiente. |
| `POST /deliveries/{id}/complete` | `admin`, organización propietaria | Sin body. Marca la entrega como entregada y la solicitud como atendida. |

Body de solicitud:

```json
{
  "fechaSolicitud": "2026-03-01",
  "motivo": "Apoyo alimentario",
  "numeroIntegrantes": 4,
  "prioridad": "media",
  "alimentos": [
    {
      "idAlimento": 1,
      "cantidad": 2
    }
  ]
}
```

`motivo` y una lista no vacía de alimentos son obligatorios. `fechaSolicitud`, `numeroIntegrantes` y `prioridad` son opcionales; las cantidades deben ser mayores que cero. El perfil del beneficiario se obtiene de la sesión; no envíes un `idBeneficiario` para elegir otro perfil. Los alimentos deben existir y no repetirse.

Body de actualización de entrega:

```json
{
  "fechaEntrega": "2026-03-05",
  "responsable": "Persona responsable",
  "observaciones": "Entregar en recepción"
}
```

El servicio crea solicitud y alimentos relacionados de forma persistente. Al servir una solicitud, backend bloquea y asigna una pendiente, vincula la organización y crea su entrega de forma transaccional. Las solicitudes asignadas y entregas completadas ya no se pueden editar como pendientes.

## 4. Cómo se guardan y enlazan los datos

La persistencia de los módulos del contrato actual se realiza en PostgreSQL mediante repositorios JDBC; Neon es el proveedor de base de datos configurado para despliegue. Los datos no son solo listas en memoria. Las colas FIFO que aparecen en la lógica de validación de organizaciones y asignación de reclamos se reconstruyen a partir de filas persistidas y sirven para determinar el orden; no son el almacenamiento principal.

Relaciones funcionales relevantes:

1. `usuarios` referencia `roles`. El login verifica la contraseña BCrypt, el estado y, si se envía, el rol solicitado.
2. `beneficiarios`, `comercios` y `organizaciones` son perfiles separados con vínculo a su cuenta. Una cuenta puede registrarse sin perfil y completarlo después.
3. Beneficiarios registrados por una organización pertenecen a esa organización y no necesariamente tienen cuenta propia.
4. Una solicitud pertenece a un beneficiario y contiene alimentos/cantidades; al asignarse, se vincula a una organización y se crea una entrega.
5. Un inventario pertenece a un comercio o a una organización, y contiene lotes. La cantidad del inventario se recalcula a partir de los lotes.
6. Una donación pertenece al comercio que la creó y tiene detalles de alimentos; organizaciones activas registran reclamos en una cola FIFO.
7. Las recetas se relacionan con alimentos mediante sus ingredientes. Las preferencias y alergias del beneficiario referencian catálogos de la base.

Los IDs de relaciones deben venir de los catálogos/endpoints disponibles. No hardcodees los IDs de la colección Postman: pueden diferir entre Neon, local y otros entornos. Evita borrados cuando un registro está referenciado; la API devuelve `409` y, para alimentos, normalmente conviene cambiar el estado a `inactivo`.

## 5. Errores y respuestas

La mayoría de errores del controlador global usan este formato:

```json
{
  "message": "Descripción del error"
}
```

Algunos endpoints tienen respuestas propias, por ejemplo el `404` de usuario usa `{"mensaje":"Usuario no encontrado"}`. Usa principalmente el código HTTP para decidir el flujo; no dependas de comparar el texto exacto del mensaje.

| Código | Significado habitual |
|---|---|
| `400` | JSON inválido, validación fallida o datos/referencias inválidas. |
| `401` | Falta token, token inválido/vencido o credenciales incorrectas. |
| `403` | Rol sin permiso, acceso a un recurso ajeno o una organización aún no activa. |
| `404` | Recurso inexistente, sin perfil asociado o sin elementos pendientes. |
| `409` | Correo/perfil duplicado, estado incompatible con la operación o restricción de integridad. |
| `201` | Recurso creado. |
| `200` | Consulta o actualización completada. |

Los DTOs usan validación del servidor. Presenta mensajes de error del `message` al usuario cuando corresponda, pero valida también en el frontend para mejorar la experiencia; la validación del cliente no sustituye la del backend.

## 6. Flujo sugerido para el frontend

### Una persona beneficiaria

1. Registra una cuenta con `role: "beneficiario"` (con o sin el objeto `beneficiario`).
2. Inicia sesión y conserva el token de forma segura.
3. Si no creó perfil al registrarse, crea uno con `POST /beneficiarios`.
4. Carga catálogos de alergias/preferencias y configura las listas con los PUT de reemplazo.
5. Consulta recetas/recomendaciones y crea solicitudes. El backend resuelve el perfil desde el token.

### Un comercio

1. Registra la cuenta y su perfil en la misma operación o registra primero solo la cuenta.
2. Si falta perfil, lo crea con `POST /commerces`.
3. Administra inventarios y lotes propios.
4. Crea donaciones. Consulta reclamos y asigna al siguiente; una donación ya asignada no puede editarse.

### Una organización

1. Registra cuenta y perfil (o crea el perfil con `POST /organizaciones` después).
2. Espera validación de un administrador. Mientras esté pendiente, no puede servir solicitudes ni reclamar donaciones.
3. Una organización activa puede registrar beneficiarios sin cuenta, consultar los registrados y atender solicitudes.
4. Consulta sus entregas y confirma la recepción de donaciones asignadas.

### Administración

Administra cuentas, roles sin perfil, catálogos, alimentos/recetas, beneficiarios y el estado de organizaciones. Un cambio de rol o estado de cuenta no debe confundirse con crear el perfil de negocio correspondiente.

## 7. Postman y comprobación

La colección está en `Postman/NutriCom.postman_collection.json`. Importa el archivo en Postman y revisa las variables de colección antes de ejecutar:

- `Url` tiene el valor desplegado terminado en `/api`.
- `baseUrl` tiene el origen sin `/api`.

Algunas carpetas usan `Url` y otras `baseUrl`; ambas variables deben apuntar al mismo entorno. Las pruebas de escritura modifican la base de datos configurada, así que no ejecutes contra producción sin revisar los bodies y datos de prueba.

Históricamente se verificaron contra Render los endpoints de health y conexión a base, y se hicieron pruebas de login/roles con cuentas de prueba. En esas pruebas, varias rutas de perfiles dieron `404` porque algunas cuentas no tenían perfil vinculado. Eso confirma que cuenta y perfil son recursos separados; no garantiza que la instancia siga activa ni que todos los endpoints estén verificados hoy. Para validar el entorno actual, empieza con `GET /health` y `GET /health/db`, y luego prueba con cuentas y datos preparados para ese entorno.
