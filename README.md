# notification-service-sagant
Prueba Técnica Sagant - Servicio de Notificaciones Distribuido

# 1. Introducción
El servicio de notificaciones distribuido desarrollado permite a un usuario generar nuevas notificaciones utilizando un servicio API REST `POST /api/notifications`. Esas notificaciones se persisten en una Base de Datos SQL Postgres y luego son procesadas por tareas recurrentes de despacho que se encargan de procesar y realizar el envío de la notificación utilizando el canal correspondiente y manejando errores.

El sistema está montado sobre Docker y armado para un despliegue sencillo de toda la aplicación.


# 2. Componentes
La aplicación utiliza:
    - Docker Compose
    - Postgres 17
    - Java 21
    - Spring Boot 4.2.0


# 3. Diseño
La aplicación se divide en tres componentes:

1) La API Java para generar nuevas Notificaciones. Esta API corre en la solución en el puerto 8080 y tiene disponible el servicio `POST /api/notifications` que permite generar una nueva notificación.

2) Base de Datos Postgres SQL, que contiene una única tabla, `Notifications`. En la tabla se almacenan los datos de las notificaciones generadas.

3) Tarea programada de despacho de Notificaciones, que verifica las notificaciones que se encuentran disponibles y procesa la siguiente a despachar.


# 4. Notificaciones
Se define una notificación con las siguientes características:

Datos de la notificación:
    - `Recipient` - Destinatario de la notificación (cualquier valor para `LOG`, URL para tipo `SERVICE`, mail para tipo `EMAIL`)
    - `Channel` - Tipo de canal para la notificación (`LOG`, `SERVICE`, `EMAIL`)
    - `Subject` - Asunto de la Notificación
    - `Body` - Cuerpo / Mensaje de la Notificación
    - `Priority` - Prioridad de despacho de la notificación (`HIGH`, `MEDIUM`, `LOW`)
    - `Metadata` - Otros datos para incorporar en la notificación

Y además se definen los siguientes campos para el proceso de despacho de notificaciones
    - `Created_At` - Fecha en la que se creó la notificación
    - `Status` - Estado de la notificación (`PENDING`, `IN_PROGRESS`, `SENT`, `FAILED`)
    - `Attempts` - Cantidad de intentos de envío ya realizados que fallaron
    - `Next_Attempt_At` - Timestamp para realizar el siguiente reintento luego de que fallara el intento anterior de despacho
    - `Locked_At` - Timestamp para lockear una notificación que se está procesando y evitar problemas de concurrencia
    - `Last_Error` - Último error reportado al intentar despachar esa notificación


Los datos de la notificación son los generados al crear una nueva notificación utilizando el endpoint `POST /api/notifications` (en 4.1 se deja un ejemplo de cómo generar una notificación), mientras que la información de despacho es utilizada para la información de estado de la notificación mientras es procesada para ser enviada.

# 4.1. Crear una Notificación
Una nueva notificación es creada llamando al servicio `POST /api/notifications`, que responde `202` y el estado `PENDING` si no ocurre ningún error. Deja la notificación en BD en estado `PENDING` para que luego el despacho la tome y procese

# 4.1.1. Notificación de tipo LOG
Al procesarse el JSON queda en el log del contenedor de la aplicación.

Ejemplo para generar una notificación de tipo `LOG`:

```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -H "X-Api-Key: testapikey" \
  -d '{"recipient":"user@example.com","channel":"LOG","subject":"Aviso","body":"Texto del mensaje","priority":"HIGH","metadata":{"origen":"curl"}}'
```

# 4.1.2. Notificación de tipo SERVICE
Al procesarse el JSON es enviado a la API REST en la URL indicada en `Recipient`.

Ejemplo para generar una notificación de tipo `SERVICE`:

```bash
curl -X POST http://localhost:8080/api/notifications \
  -H "Content-Type: application/json" \
  -H "X-Api-Key: testapikey" \
  -d '{"recipient":"https://httpbin.org/post","channel":"SERVICE","subject":"Aviso","body":"Texto del mensaje","priority":"MEDIUM","metadata":{"origen":"curl"}}'
```

# 4.2. Controles sobre Notificaciones
Al generar una nueva notificación el sistema realiza controles al crear el "Record" de la notificación (`NotificationRequest`), previo al alta en BD, para validar que los datos enviados sean correctos. Notificaciones con datos no válidos / incompletos son rechazadas y el servicio responde con un error.

En `NotificationRequest` se usa el control `@NotBlank` para los campos `Recipient`, `Subject` y `Body`, para evitar que vengan valores vacíos para estos campos

Además se usa `@NotNull` en los dos campos que representan enums, `Channel` y `Priority`, para evitar que esos campos traigan valores nulos (o directamente no exista el campo).


# 5. Decisiones

# 5.1. Cola de Notificaciones
Para la implementación de la cola de notificaciones se decidió utilizar directamente la propia tabla como cola de notificaciones. La lógica de despacho hace una consulta SQL buscando cuál es la siguiente notificación a procesar, tomando solo aquellas que están pendientes de ser procesadas (y si es un reintento, que ya esté en la fecha de siguiente intento). Las filtra y ordena en base a prioridad, y toma la siguiente de la lista.

Usar directamente la tabla y no manejar una o varias colas en memoria permite ya tener resuelto el problema de caídas de sistemas y restauración de la cola de notificaciones. Al ser la propia tabla la cola, si el sistema cae, los datos siguen persistidos en BD y, una vez vuelve a levantarse, sigue operando contra la información en la tabla.

Si hubiera más de una tarea procesando notificaciones al mismo tiempo, la consulta usa `SELECT … FOR UPDATE SKIP LOCKED`, lo que bloquea la fila hasta el fin de la transacción, haciendo que la otra tarea no tome en cuenta esa fila al filtrar. Al marcarla `IN_PROGRESS` deja de estar en `PENDING`, así que no entra en la condición para ser una notificación que precisa ser procesada (solo se procesan las `PENDING`).


# 5.2. Seguridad
Para el manejo de seguridad del endpoint para crear una nueva notificación se utilizó un mecanismo sencillo de Api Key a nivel del header del servicio.

    - X-Api-Key: testapikey

Llamadas a `POST /api/notifications` que no contengan en sus cabezales el valor correcto de `X-Api-Key` serán rechazadas.

# 5.3. Canales
De los 3 canales propuestos, `LOG`, `SERVICE` e `EMAIL` se implementó el despacho de los primeros dos, `LOG` y `SERVICE`. La decisión de realizar los primeros dos canales en esta versión inicial corresponde a un tema de facilidad en los papeles para garantizar la entrega en tiempo y forma, entendiendo que manejar el envío de mailing en este punto iba a requerir más tiempo que el llamado a un servicio.


# 5.4. Valores por defecto
Se definieron algunos valores hardcoded como parte de la lógica de la aplicación:

    - Cantidad máxima de intentos: 3 (un intento inicial y 2 reintentos)
    - Tiempo entre reintentos: 10 segundos
    - Tiempo entre ejecución del despacho: 5 segundos

# 5.5. La misma solución con Jakarta EE
La lógica general es la misma. Generar un servicio POST con Jakarta y vamos a manejar la Notificación también como su propia entidad. Si queremos ir igual que en Spring Boot, podemos usar Jakarta Concurrency para el despacho, pero podríamos también manejarlo con hilos de Java directamente (algo que también podíamos hacer en Spring Boot). 

Seguiríamos utilizando la tabla como cola, esa idea no cambia.

# 6. Ejecución

# 6.1. Requerimientos
Únicamente es necesario contar con Docker con Compose instalado en el equipo. Java y Maven se usan al construir la imagen. El contenedor de la aplicación corre con un JRE y el jar. Postgres corre en su propio contenedor.

# 6.2. Iniciar aplicación
Para levantar la aplicación ejecutar desde la raíz del repositorio el comando

```bash
docker compose up --build
```

Ese comando levanta en el puerto 8080 la imagen de Docker de la app Java que maneja la API para generar notificaciones y el despacho de las mismas.

También levanta la imagen con la base de datos Postgres en el puerto 5432. La Base de datos es inicializada usando Flyway, creando de ser necesario la tabla `notifications`.

# 6.3. Datos de acceso a BD

    - Base: notifications
    - Tabla: notifications
    - Usuario: app
    - Contraseña: NotifyMe2026*

Estos datos ya se encuentran hardcoded en `docker-compose.yml`.

# 6.4. Tests
Con la base levantada (`docker compose up`), desde `techtest`:

```bash
./mvnw test
```

`NotificationRetryTest` no usa la base: prueba que al tercer fallo la notificación pasa a `FAILED`, controlando en cada intento intermedio que se manejen correctamente los cambios de estado.

`NotificationApiTest` llama al `POST /api/notifications` contra Postgres y valida:
    - Que se rechacen llamados sin X-API-KEY, respondiendo 401
    - Que se rechacen llamados con X-API-KEY incorrecta, respondiendo acá también 401
    - Que de error sin la información de la Notificación no viene completa (en el caso que hay, valida que falle si `Recipient` es vacío), respondiendo 400.
    - Que con un body válido responde 202 y deja la fila en `PENDING`.