# LAFORSE-HG – Sistema de gestión de solicitudes y casos periciales

Proyecto final del curso Marcos de Desarrollo Web (UTP, 2026-2).
Spring Boot 3.3 · Thymeleaf · Bootstrap 5 · Spring Data JPA (Hibernate) · MySQL 8 · Bean Validation ·
**Spring Security 6 (login por roles, BCrypt, CSRF) · JWT para la API REST (JJWT 0.12)**.

## Novedades del proyecto final (sobre el Avance 3)
- **Login** con formulario propio (`/login`), cierre de sesión y página 403 (`/acceso-denegado`).
- **Roles**: `ADMIN` administra todo; `PERITO` solo ve y actualiza **sus** casos (no crea, no elimina, no entra a peritos, solicitudes ni usuarios).
- **Contraseñas con BCrypt** (tabla `usuario`); nunca se guardan en texto plano.
- **API REST protegida con JWT**: `POST /api/auth/login` devuelve el token; las demás rutas exigen `Authorization: Bearer <token>`.
- **CSRF** activo en todos los formularios web.
- **Administración de usuarios** (`/usuarios`): alta con validaciones y activar/desactivar cuentas.
- Paquetes según el checklist de la sustentación: `config`, `controller`, `dto`, `entity`, `repository`, `security`, `service`.
- 33 pruebas automáticas (13 nuevas de seguridad).

## Cuentas de prueba
| Usuario | Contraseña | Rol | Qué puede hacer |
|---|---|---|---|
| `admin` | `Admin2026` | Administrador | Todo |
| `jramirez` | `Perito2026` | Perito | Ver y editar sus 3 casos |
| `mtorres` | `Perito2026` | Perito | Ver y editar sus casos |
| `aquispe` | `Perito2026` | Perito | Ver y editar sus casos |

> Son contraseñas de demostración: cámbielas antes de usar el sistema en serio.

## 1. Preparar MySQL
1. Abrir MySQL Workbench y ejecutar `database/laforse_db.sql` (crea `laforse_db`, las 4 tablas y los datos iniciales).
2. Usuario y clave de MySQL: por defecto `root` **sin clave** (como viene XAMPP). Si su MySQL tiene clave,
   defina la variable de entorno `DB_PASSWORD` (y `DB_USER` si no es root) o edítela en
   `src/main/resources/application.properties`.

> Si no se ejecuta el script, la aplicación crea la BD (`createDatabaseIfNotExist=true`), Hibernate crea las tablas
> (`ddl-auto=update`) y `DataSeeder` carga los mismos datos de ejemplo.

## 2. Ejecutar
- NetBeans: abrir la carpeta del proyecto → **Run** (usa `LaforseApplication`).
- Consola: `mvn spring-boot:run`

Abrir http://localhost:8080 e ingresar con una de las cuentas de prueba.

**Plan B sin MySQL** (si falla la base de datos en la exposición): perfil `demo` con H2 en memoria.

    mvn spring-boot:run -Dspring-boot.run.profiles=demo

## 3. Pruebas automáticas
    mvn test

Las pruebas usan H2 en memoria en modo MySQL (`src/test/resources/application.properties`), por lo que no tocan la BD real.
Incluyen: páginas, formulario de contacto, CRUD de casos y peritos, reglas de negocio, API REST y
seguridad (login correcto e incorrecto, BCrypt, CSRF, permisos por rol, JWT válido, alterado y sin token).

## Rutas
| Método y ruta | Descripción |
|---|---|
| GET / , /nosotros, /servicios, /servicios/{id}, /herramientas | Páginas informativas (servicios leídos desde MySQL) |
| GET/POST /contacto | Formulario público: guarda la solicitud en la tabla `solicitud` |
| GET /casos?estado=&q= | Listado de casos con filtro por estado y búsqueda |
| GET /casos/nuevo[?solicitud=id] · POST /casos | Registrar caso (desde cero o a partir de una solicitud) |
| GET /casos/{id}/editar · POST /casos/{id} | Editar caso |
| POST /casos/{id}/eliminar | Eliminar caso (con modal de confirmación) |
| GET /peritos · /peritos/nuevo · /peritos/{id}/editar · POST /peritos · POST /peritos/{id}/eliminar | CRUD de peritos |
| GET /solicitudes · POST /solicitudes/{id}/estado · POST /solicitudes/{id}/eliminar | Bandeja de solicitudes |
| GET /login · POST /login · POST /logout | Inicio y cierre de sesión (Spring Security) |
| GET /usuarios · /usuarios/nuevo · POST /usuarios · POST /usuarios/{id}/estado | Administración de usuarios (solo ADMIN) |
| POST /api/auth/login | Devuelve un JWT (`{"username","password"}`) |
| GET/POST /api/casos · GET/PUT/DELETE /api/casos/{id} | API REST en JSON con `Authorization: Bearer <token>` (ver `docs/LAFORSE-API.postman_collection.json`) |

### Permisos por rol
| Ruta | Público | PERITO | ADMIN |
|---|---|---|---|
| `/`, `/nosotros`, `/servicios`, `/herramientas`, `/contacto` | ✔ | ✔ | ✔ |
| `/casos` (listar, editar) | — | solo sus casos | ✔ |
| `/casos/nuevo`, eliminar caso | — | — | ✔ |
| `/peritos`, `/solicitudes`, `/usuarios` | — | — | ✔ |
| `GET`/`PUT /api/casos` | — | solo sus casos | ✔ |
| `POST`/`DELETE /api/casos` | — | — | ✔ |

## Reglas de negocio
- Un perito solo ve y edita los casos asignados a él, y no puede reasignarlos.
- El nombre de usuario es único; una cuenta de rol Perito debe estar vinculada a un perito activo.
- Nadie puede desactivar su propia cuenta; una cuenta desactivada no inicia sesión ni obtiene tokens.
- El número de expediente (`PJ-AAAA-NNNN`) y el correo del perito son únicos.
- La fecha de inicio de un caso no puede ser futura.
- Solo se asignan casos nuevos a peritos activos.
- Un caso con **Dictamen entregado** queda cerrado: no se edita ni se elimina.
- No se elimina un perito con casos asignados (se desactiva).
- Una solicitud que generó un caso no se elimina; al abrir el caso pasa a **Atendida**.
- Una solicitud con urgencia **Crítica** abre el caso con estado **Urgente**.

## Estructura
- `entity/` – entidades JPA `Servicio`, `Perito`, `Solicitud`, `Caso`, `Usuario` y enums (`Rol`, `EstadoCaso`...)
- `security/` – `SecurityConfig` (reglas por rol, dos cadenas de filtros), `JwtService`, `JwtAuthFilter`,
  `UsuarioDetailsService`, `UsuarioActual` y respuestas JSON 401/403
- `repository/` – interfaces `JpaRepository`
- `service/` – lógica y reglas de negocio (`@Transactional`)
- `controller/` – vistas Thymeleaf; `controller/api/` – `CasoRestController`
- `dto/` – `CasoForm`, `CasoResponse`, `ContactoForm`, `UsuarioForm`, `LoginRequest`, `TokenResponse`
- `exception/` – excepciones y manejadores (`WebExceptionHandler`, `ApiExceptionHandler`)
- `config/DataSeeder` – datos iniciales y cuentas de prueba (con BCrypt)

## Entregables del Proyecto Final
| Archivo | Contenido |
|---|---|
| [`docs/entregables/ProyectoFinal_LAFORSE_Jens.docx`](docs/entregables/ProyectoFinal_LAFORSE_Jens.docx) | Informe final (Word): Project Charter, BD, servicios, seguridad (roles, BCrypt, JWT), integración, interfaces, pruebas, UML y anexos |
| [`docs/entregables/ProyectoFinal_LAFORSE_Jens.pdf`](docs/entregables/ProyectoFinal_LAFORSE_Jens.pdf) | El mismo informe en PDF |
| [`docs/entregables/ProyectoFinal_Exposicion_LAFORSE.pptx`](docs/entregables/ProyectoFinal_Exposicion_LAFORSE.pptx) | Presentación de la exposición final (12 diapositivas, con guion en las notas) |

## Entregables del Avance 3
| Archivo | Contenido |
|---|---|
| [`docs/entregables/Avance03_ProyectoFinal_LAFORSE_Jens.pdf`](docs/entregables/Avance03_ProyectoFinal_LAFORSE_Jens.pdf) | Informe: diseño de BD, servicios, integración, interfaces, pruebas, UML y anexos |
| [`docs/entregables/Avance03_Exposicion_LAFORSE.pptx`](docs/entregables/Avance03_Exposicion_LAFORSE.pptx) | Presentación de la exposición (9 diapositivas) |

## Video de la exposición
▶️ **[Ver la exposición del Avance 3 en YouTube](https://www.youtube.com/playlist?list=PLMEk-IU6stbw)** (29/10/2026)

**Autor:** Jens Fabrizio Colchado Chavez · Universidad Tecnológica del Perú · Marcos de Desarrollo Web (100000S52T)
