# Gas El Volcán Backend

Backend de la tienda de distribución de gas, compuesto por seis microservicios Spring Boot con MySQL/MariaDB y migraciones Liquibase.

## Arquitectura

| Servicio | Puerto | Base de datos | Responsabilidad |
| --- | --- | --- | --- |
| `auth` | 9090 | Sin base de datos | Emite y valida JWT, expone registro y login delegando las cuentas a `usuarios`. |
| `usuarios` | 9092 | `gaselvolcan_usuarios` | Cuentas, contraseñas, perfiles y roles. También atiende las llamadas internas de `auth`. |
| `catalogo` | 9091 | `gaselvolcan_catalogo` | Productos, inventario y reserva/liberación de stock. |
| `pedido` | 9095 | `gaselvolcan_pedidos` | Creación, seguimiento, estados y pago de pedidos. |
| `formulario` | 9093 | `gaselvolcan_formulario` | Recepción y gestión de mensajes de contacto. |
| `pago` | 9094 | `gaselvolcan_pagos` | Registro, confirmación y reembolso de pagos de pedidos. |

Los seis servicios comparten `JWT_SECRET` y `JWT_ISSUER`. `auth` emite los tokens de usuario; `usuarios`, `catalogo`, `pedido`, `formulario` y `pago` validan esos tokens localmente. Las llamadas entre servicios usan tokens de servicio de corta duración con rol `SERVICE`, firmados con el mismo secreto.

Flujos entre servicios:

- `auth` consulta a `usuarios` para autenticar credenciales y registrar cuentas.
- `pedido` consulta a `catalogo` para reservar stock y obtener los precios autorizados; al cancelar, libera el stock.
- `pago` consulta a `pedido` para validar el monto y el estado del pedido, y luego actualiza su estado de pago.
- `catalogo` no conoce pedidos ni pagos; solo administra productos y stock.

## Configuración local

Requisitos: Java 21 o superior, MySQL/MariaDB y los Maven Wrapper incluidos en cada carpeta.

Cree las bases de datos con los nombres por defecto:

```sql
CREATE DATABASE gaselvolcan_usuarios CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE gaselvolcan_catalogo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE gaselvolcan_pedidos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE gaselvolcan_formulario CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE gaselvolcan_pagos CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Variables principales:

| Variable | Uso |
| --- | --- |
| `JWT_SECRET` | Secreto compartido por todos los servicios. Se recomienda Base64, pero también se acepta Base64URL o texto plano de al menos 32 bytes. En producción es obligatorio; el perfil local tiene un valor de desarrollo por defecto. |
| `JWT_ISSUER` | Emisor de los tokens. Por defecto `gaselvolcan-auth`. |
| `USUARIOS_DB_URL`, `USUARIOS_DB_USER`, `USUARIOS_DB_PASSWORD` | Conexión de `usuarios`. Si no existen, se usan `AUTH_DB_URL`, `AUTH_DB_USER` y `AUTH_DB_PASSWORD`. |
| `CATALOGO_DB_URL`, `CATALOGO_DB_USER`, `CATALOGO_DB_PASSWORD` | Conexión de `catalogo`. |
| `PEDIDO_DB_URL`, `PEDIDO_DB_USER`, `PEDIDO_DB_PASSWORD` | Conexión de `pedido`. |
| `FORMULARIO_DB_URL`, `FORMULARIO_DB_USER`, `FORMULARIO_DB_PASSWORD` | Conexión de `formulario`. |
| `PAGO_DB_URL`, `PAGO_DB_USER`, `PAGO_DB_PASSWORD` | Conexión de `pago`. |
| `USUARIOS_SERVICE_URL` | URL de `usuarios` usada por `auth`. Por defecto `http://localhost:9092`. |
| `CATALOGO_SERVICE_URL` | URL de `catalogo` usada por `pedido`. Por defecto `http://localhost:9091`. |
| `PEDIDO_SERVICE_URL` | URL de `pedido` usada por `pago`. Por defecto `http://localhost:9095`. |
| `APP_CORS_ALLOWED_ORIGIN` | Origen permitido del frontend. Por defecto `http://localhost:5173`. |
| `INITIAL_ADMIN_EMAIL`, `INITIAL_ADMIN_PASSWORD`, `INITIAL_ADMIN_NAME` | Administrador inicial de `usuarios`. |
| `INITIAL_VENDEDOR_EMAIL`, `INITIAL_VENDEDOR_PASSWORD`, `INITIAL_VENDEDOR_NAME` | Vendedor inicial opcional de `usuarios`. |
| `USUARIOS_TIMEOUT_MS`, `CATALOGO_TIMEOUT_MS`, `PEDIDO_TIMEOUT_MS` | Tiempo máximo de espera de las llamadas HTTP entre servicios. |

La creación del administrador y del vendedor iniciales ocurre solo si se informan correo y contraseña en el entorno; no existe una contraseña predeterminada en el código. El registro público siempre asigna el rol `USER`.

En los perfiles locales, las conexiones usan por defecto el usuario `root` sin contraseña para desarrollo con XAMPP/MariaDB; los perfiles `prod` siguen exigiendo las variables de entorno.

Las migraciones Liquibase se ejecutan al iniciar `usuarios`, `catalogo`, `pedido`, `formulario` y `pago`. `auth` no tiene base de datos ni migraciones. Para reutilizar los datos de una instalación anterior de `auth`, configure `USUARIOS_DB_URL` con la base antigua de `auth` o mantenga las variables `AUTH_DB_*`; si empieza desde cero, use `gaselvolcan_usuarios`. Realice una copia de seguridad antes de aplicar migraciones sobre datos existentes.

Si viene de la versión anterior, las tablas `pedidos` y `detalle_pedido` de `gaselvolcan_catalogo` ya no se utilizan. El servicio `pedido` crea su propio esquema en `gaselvolcan_pedidos`; los pedidos antiguos deben copiarse a la nueva base para conservar el historial.

## API de Auth (puerto 9090)

- `POST /auth/registro`: crea una cuenta `USER` a través de `usuarios` y devuelve un JWT.

  ```json
  {
    "nombre": "Ana Pérez",
    "correo": "ana@example.com",
    "telefono": "912345678",
    "direccion": "Calle 1",
    "password": "una-clave-de-al-menos-8-caracteres"
  }
  ```

- `POST /auth/login`: recibe `correo` y `password`; responde con `token`, `correo`, `nombre`, `telefono`, `direccion` y `rol`.
- `POST /auth/validar`: recibe `Authorization: Bearer <token>` y responde con `id`, `correo`, `rol` y `expiraEn`. Si el token no es válido responde `401`.

El JWT dura una hora e incluye el identificador del usuario, el correo y el rol. No hay renovación automática de token.

## API de Usuarios (puerto 9092)

Todas las rutas públicas requieren JWT de `auth`, salvo las internas, que requieren un token de servicio con rol `SERVICE`.

- `GET /api/usuarios`: lista usuarios. Solo `ADMIN`.
- `POST /api/usuarios`: crea una cuenta indicando `nombre`, `correo`, `telefono`, `direccion`, `password` y `rol`. Solo `ADMIN`.
- `GET /api/usuarios/perfil` y `PUT /api/usuarios/perfil`: consulta y actualiza el perfil del usuario autenticado.
- `GET /api/usuarios/{id}` y `PUT /api/usuarios/{id}`: consulta y actualiza un usuario; el propio usuario o un `ADMIN`.
- `PATCH /api/usuarios/{id}/rol`: cambia el rol a `USER`, `VENDEDOR` o `ADMIN`. Solo `ADMIN`.
- `DELETE /api/usuarios/{id}`: elimina una cuenta. Solo `ADMIN`.
- `POST /api/usuarios/interno/autenticar`: valida credenciales para `auth`.
- `POST /api/usuarios/interno/registrar`: crea la cuenta solicitada por `auth`.

Un administrador no puede cambiar su propio rol, eliminar su propia cuenta ni dejar el sistema sin al menos un administrador. Las contraseñas se almacenan con BCrypt y nunca se devuelven en las respuestas.

## API de Catálogo (puerto 9091)

- `GET /api/productos` y `GET /api/productos/{id}` son públicos.
- `POST /api/productos`, `PUT /api/productos/{id}`, `PATCH /api/productos/{id}/stock` y `DELETE /api/productos/{id}` requieren JWT; las operaciones de administración requieren `ADMIN`.
- `POST /api/productos/interno/reservar` es interno y requiere rol `SERVICE`. Recibe `{"productos":[{"productoId":1,"cantidad":2}]}`, valida stock, descuenta las unidades y devuelve los precios y subtotales autorizados.
- `POST /api/productos/interno/liberar` es interno y requiere rol `SERVICE`. Recibe el mismo formato y devuelve las unidades al stock.

`catalogo` ya no administra pedidos ni pagos; su única interacción con ellos es la reserva y liberación de stock para `pedido`.

## API de Pedido (puerto 9095)

Todas las rutas requieren JWT de `auth`, salvo la actualización interna de pago, que requiere rol `SERVICE`.

- `POST /api/pedidos`: crea un pedido usando `nombreDestinatario`, `telefono`, `direccion` y `productos` con `productoId` y `cantidad`. Solicita a `catalogo` la reserva de stock, recalcula precios y total, y guarda el pedido con una copia de los datos del producto.
- `GET /api/pedidos/mis-pedidos`: lista los pedidos del correo autenticado.
- `GET /api/pedidos/{id}`: permite al cliente ver su propio pedido o a un administrador ver cualquier pedido.
- `GET /api/pedidos`: lista todos los pedidos; requiere `ADMIN` o `VENDEDOR`.
- `PATCH /api/pedidos/{id}/estado`: actualiza el estado; requiere `ADMIN` o `VENDEDOR`. Estados válidos: `RECIBIDO`, `PREPARANDO`, `DESPACHADO`, `ENTREGADO` y `CANCELADO`.
- `PATCH /api/pedidos/{id}/pago`: es interno, requiere rol `SERVICE` y lo usa `pago` para marcar o desmarcar el pedido como pagado.

La respuesta de un pedido incluye `pagado`, `pagadoEn` y `referenciaPago`. Un pedido pagado no puede cancelarse hasta que se reembolse el pago. Al cancelar un pedido no pagado antes del despacho se libera el stock en `catalogo`.

## API de Formulario (puerto 9093)

- `POST /api/formularios`: público; recibe `nombre`, `email`, `asunto` y `mensaje`.
- `GET /api/formularios`: lista los mensajes; requiere `ADMIN` o `VENDEDOR`.
- `PATCH /api/formularios/{id}/leido`: marca un mensaje como leído; requiere `ADMIN` o `VENDEDOR`.
- `DELETE /api/formularios/{id}`: elimina un mensaje; requiere `ADMIN`.

## API de Pago (puerto 9094)

- `POST /api/pagos`: requiere JWT. Body:

  ```json
  {
    "pedidoId": 1,
    "metodoPago": "DEBITO"
  }
  ```

- `GET /api/pagos/mis-pagos`: lista los pagos del usuario autenticado.
- `GET /api/pagos/{id}` y `GET /api/pagos/pedido/{pedidoId}`: consulta un pago o el pago de un pedido; el propio cliente o un usuario con rol `ADMIN` o `VENDEDOR`.
- `GET /api/pagos`: lista todos los pagos; requiere `ADMIN` o `VENDEDOR`.
- `PATCH /api/pagos/{id}/confirmar`: confirma un pago pendiente; requiere `ADMIN` o `VENDEDOR`.
- `PATCH /api/pagos/{id}/reembolsar`: reembolsa un pago aprobado; requiere `ADMIN`.

Métodos aceptados: `EFECTIVO`, `DEBITO`, `CREDITO` y `TRANSFERENCIA`; el valor se acepta sin distinguir mayúsculas de minúsculas. El monto siempre se obtiene desde `pedido`, nunca desde el cliente. Los pagos electrónicos se aprueban de forma simulada al registrarse; `EFECTIVO` queda `PENDIENTE` hasta que un administrador o vendedor lo confirme. Un pago aprobado marca el pedido como pagado en `pedido`; un reembolso vuelve a dejar el pedido como no pagado. No se integra una pasarela real ni se almacenan datos de tarjetas.

## Conexión con el frontend React

El frontend usa las siguientes variables:

```env
VITE_AUTH_API_URL=http://localhost:9090
VITE_CATALOGO_API_URL=http://localhost:9091
VITE_USUARIOS_API_URL=http://localhost:9092
VITE_FORMULARIO_API_URL=http://localhost:9093
VITE_PAGO_API_URL=http://localhost:9094
VITE_PEDIDO_API_URL=http://localhost:9095
```

El frontend React ya está conectado a los seis servicios. Configura estas variables en su archivo `.env.local` y ejecuta `npm run dev` en la carpeta del frontend. El login y registro usan `auth`; el catálogo y la gestión de productos usan `catalogo`; los pedidos se crean y consultan en `pedido`; al confirmar la compra el frontend registra el pago en `pago` y muestra su estado; el perfil y la administración de usuarios usan `usuarios`; los mensajes de contacto usan `formulario`.

El panel administrativo del frontend incluye productos, pedidos, pagos, mensajes, usuarios, categorías y reportes. Los pagos en efectivo quedan pendientes hasta que un administrador o vendedor los confirme desde la pestaña de pagos.

## Colección de Postman

La carpeta `postman` contiene:

- `GasElVolcanFSII.postman_collection.json`
- `GasElVolcanFSII.postman_environment.json`

Importe ambos archivos en Postman, seleccione el entorno `Gas El Volcan - Local` y verifique que `admin_email` y `admin_password` correspondan a una cuenta `ADMIN` existente en `usuarios`. El registro de la colección crea un cliente de prueba con un correo único y los scripts guardan automáticamente los tokens e identificadores necesarios.

Ejecute la colección completa con el Collection Runner. Incluye 43 peticiones de `auth`, `usuarios`, `catalogo`, `pedido`, `pago` y `formulario`, más una carpeta `Seguridad - sin token (401)` cuyas peticiones deben ser rechazadas sin `Authorization`. Los endpoints internos con rol `SERVICE` no se incluyen porque los consumen los propios microservicios.

Las rutas públicas son `POST /auth/login`, `POST /auth/registro`, `GET /api/productos`, `GET /api/productos/{id}` y `POST /api/formularios`. Todas las demás requieren un JWT válido; las peticiones de administración requieren rol `ADMIN` o `VENDEDOR` según corresponda.

## Ejecución

Antes de iniciar los servicios, compruebe que MySQL/MariaDB esté activo. En producción defina `JWT_SECRET` en la terminal o en la configuración de ejecución de su IDE; el perfil local tiene un valor de desarrollo por defecto. Los demás valores tienen defaults locales para XAMPP o se configuran según el entorno.

Configure las variables de entorno de cada servicio y ejecute desde su carpeta:

```powershell
cd usuarios
.\mvnw.cmd spring-boot:run
```

Repita en `auth`, `catalogo`, `pedido`, `formulario` y `pago` en otra terminal. Inicie `usuarios` antes de `auth`, `catalogo` antes de `pedido` y `pedido` antes de `pago`.

Las pruebas usan H2 en memoria y no requieren MySQL:

```powershell
cd auth
.\mvnw.cmd test
```

La documentación OpenAPI está disponible en `/doc/swagger-ui.html` de cada servicio.

## Seguridad

- Las contraseñas se cifran con BCrypt en `usuarios` y nunca se exponen en respuestas.
- El registro público solo crea usuarios `USER`; los roles administrativos se asignan con el administrador inicial o con `POST /api/usuarios`.
- Los endpoints internos de `usuarios`, `catalogo` y `pedido` exigen un token de servicio con rol `SERVICE`.
- Los errores de autenticación responden `401` y los de autorización `403`.
- Las consultas de pedidos cargan sus detalles en una sola consulta para evitar el problema N+1.
- Los clientes JWT y HTTP reutilizan sus componentes y tiempos de espera configurados.
