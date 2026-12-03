# 04 - Arquitectura

## Capas reales del proyecto

```
Navegador (Bootstrap 5 + CSS propio + JS)
        |
        v
AuthInterceptor  ->  sesion HTTP + token CSRF + @RolPermitido
        |
        v
@Controller (controller/)  ->  validacion Jakarta + reglas de negocio
        |
        +--> repository/  (Spring Data JPA: consultas y CRUD simple)
        |
        +--> dao/         (EntityManager + @Transactional, solo operaciones compuestas)
        |
        v
Hibernate / JPA  ->  MySQL 8 (base discoteca)
        |
        v
Thymeleaf (templates/)  ->  HTML servido
```

**No existe capa service.** El controlador orquesta; el repositorio resuelve la
persistencia simple; el DAO concentra lo que debe ser atomico.

**No existe API REST.** Solo `@Controller` con vistas y formularios HTML. Los
envios usan POST + `redirect:` (patron POST-Redirect-GET) y `RedirectAttributes`
para los mensajes flash. No hay `@RestController`, `@ResponseBody` ni rutas `/api`.

## Paquetes

| Paquete | Contenido |
|---|---|
| `config` | `WebConfig` (registro del interceptor), `CatalogosIniciales` (siembra de roles) |
| `controller` | `AuthController`, `DashboardController`, `UsuarioController`, `EventoController`, `ClienteController`, `ReservaController`, `TaquillaController`, `IngresoController` |
| `entity` | 13 entidades JPA + 10 enums de estado y catalogo |
| `repository` | 12 interfaces `JpaRepository` (los detalles de venta se guardan en cascada) |
| `dao` | `OperacionDao` + `OperacionException`: reservas, venta de entradas, anulacion e ingreso con `@Transactional` y bloqueo pesimista |
| `security` | `SesionUsuario`, `RolPermitido`, `AuthInterceptor`, `CabecerasSeguridadFilter` |
| `util` | `ClaveUtil` (PBKDF2), `CodigoUtil` (RES-00001 / ENT-00001 a id) |

## Seguridad

- **Sesion HTTP** con atributo `usuarioSesion` que guarda id, nombre, usuario y rol.
- **PBKDF2-HMAC-SHA256**, 120 000 iteraciones, salt de 16 bytes, formato
  `pbkdf2$iteraciones$salt$hash`. La clave nunca se guarda en claro.
- **Rotacion de sesion** (`changeSessionId`) al autenticar, para evitar fijacion.
- **CSRF**: token de 24 bytes por sesion, exigido en todo POST. Si falla, se
  redirige a `/acceso-denegado?motivo=csrf`.
- **Autorizacion** con `@RolPermitido` a nivel de clase o de metodo; el interceptor
  lo lee de `HandlerMethod` y bloquea antes de ejecutar el controlador.
- **Reglas de negocio** adicionales en el controlador (autodesactivacion, ultimo
  propietario, aforo insuficiente, duplicados).
- **Cookie de sesion** con `HttpOnly` y `SameSite=Lax`
  (`server.servlet.session.cookie.*`). La bandera `Secure` queda documentada para
  cuando se publique por HTTPS.
- **Cabeceras de endurecimiento** en `CabecerasSeguridadFilter` (filtro, no
  interceptor, para cubrir tambien `/css`, `/js`, `/img` y `/vendor`):
  `X-Content-Type-Options: nosniff`, `X-Frame-Options: SAMEORIGIN` y
  `Referrer-Policy: same-origin`.
- **Prototipo `sprint1/`**: no se reutiliza su autenticacion (Spring Security +
  BCrypt + capa service) porque el proyecto se construyo con sesion propia,
  interceptor y PBKDF2, y el enunciado prohibe la capa service.

## Flujo transaccional de Sprint 2

```
ReservaController / TaquillaController / IngresoController
        |
        v
OperacionDao (@Transactional)
        |
        +--> em.find(Evento.class, id, PESSIMISTIC_WRITE)   bloquea el aforo
        +--> em.find(Reserva/Entrada.class, id, PESSIMISTIC_WRITE)  bloquea el documento
        +--> valida cupos, duplicados y estado
        +--> inserta reserva / entrada / registro_ingreso
        |
        v
commit (o rollback automatico si OperacionException)
```

Las claves foraneas y los indices unicos de `registro_ingreso` (`reserva_id`,
`entrada_id`) actuan como segunda barrera contra el doble ingreso si dos
peticiones llegaran al mismo tiempo.

## Decisiones de diseno

| Decision | Motivo |
|---|---|
| Autenticacion propia en lugar de Spring Security | El enunciado no incluye Spring Security; con interceptor + anotacion se controla el 100% del flujo |
| `dao/` solo para operaciones compuestas | El enunciado permite DAO y exige integridad transaccional en ventas e ingresos |
| Repositorios `JpaRepository` | Flujo directo controlador -> repositorio, sin capa service |
| Una entidad `Entrada` adicional | La taquilla vende entradas y el enunciado no las modela; sin ella no hay aforo ni ingreso verificable |
| `turno.abierto` unico nullable | MySQL no soporta indices unicos parciales; esta columna garantiza un solo turno abierto |
| Bootstrap e iconos locales | La aplicacion funciona sin conexion a internet |
| Baja logica en usuarios y productos | Conserva la trazabilidad historica de ventas y eventos |

## Estructura de recursos

```
src/main/resources/
├── application.properties          (local, no versionado)
├── application.properties.example  (plantilla de entrega)
├── banner.txt
├── static/
│   ├── css/estilo.css
│   ├── js/app.js
│   ├── img/logo.svg
│   └── vendor/ (Bootstrap 5.3.8 + Bootstrap Icons 1.13.1)
└── templates/
    ├── index.html                  (ingreso)
    ├── auth/registro-inicial.html
    ├── dashboard/panel.html
    ├── usuarios/{listar,formulario,perfil}.html
    ├── eventos/{listar,formulario,detalle}.html
    ├── clientes/{listar,formulario}.html
    ├── reservas/{listar,formulario,detalle}.html
    ├── taquilla/index.html
    ├── ingresos/index.html
    ├── error/{acceso-denegado,4xx,5xx}.html
    └── fragments/comunes.html
```
