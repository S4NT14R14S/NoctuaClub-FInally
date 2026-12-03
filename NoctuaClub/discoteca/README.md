# Noctua Club - Sistema de gestion para una discoteca

Aplicacion web monolitica para administrar eventos, personal, clientes, reservas,
aforo, taquilla y control de ingreso; y (en el Sprint 3) inventario, ventas,
turnos, incidencias y reportes de una discoteca.

| Dato | Valor |
|---|---|
| Stack | Java 21, Spring Boot 3.5.6, Spring MVC, Thymeleaf, Bootstrap 5, JPA/Hibernate, MySQL 8, Maven |
| Puerto | 8090 |
| Base de datos | `discoteca` (MySQL 8, utf8mb4) |
| Persistencia | Controlador -> repositorio / DAO -> Hibernate (sin capa service) |
| Estado | Sprint 1 y 2 entregados y verificados; Sprint 3 planificado |

## Requisitos

- JDK 21 o superior (probado con JDK 25 compilando `--release 21`).
- MySQL 8.0 en ejecucion.
- El Maven Wrapper incluido (`mvnw` / `mvnw.cmd`). No hace falta Maven instalado.

## 1. Preparar la base de datos

Con un MySQL propio (puerto 3306) ejecuta como administrador:

```sql
CREATE DATABASE discoteca CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER 'discoteca_app'@'localhost' IDENTIFIED BY 'Discoteca#2026';
GRANT ALL PRIVILEGES ON discoteca.* TO 'discoteca_app'@'localhost';
FLUSH PRIVILEGES;
```

Tambien puedes crear el esquema completo desde el script:

```bash
mysql -u root -p < docs/schema.sql
```

Notas del entorno de desarrollo actual:

- La instancia del proyecto es el servicio de Windows **`MySQLNoctua`**
  (`Inicio: Automático`) en `127.0.0.1:3307`, con datadir
  `C:\ProgramData\mysql-noctua\data` y configuracion en
  `C:\ProgramData\mysql-noctua\my.ini`. Arranca solo al encender el equipo.
- El servicio `MySQL80` original (puerto 3306) no se modifico.
- `iniciar-bd.cmd` solo comprueba el estado del servicio y lo inicia si esta
  detenido (requiere consola de administrador).

### Comandos utiles del servicio

```powershell
Get-Service MySQLNoctua                  # estado y tipo de inicio
net stop MySQLNoctua                     # detener (consola de administrador)
net start MySQLNoctua                    # iniciar (consola de administrador)
Restart-Service MySQLNoctua              # reiniciar (consola de administrador)
```

Si algun dia hay que reinstalarlo:

```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe' --remove MySQLNoctua
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe' --install MySQLNoctua --defaults-file='C:\ProgramData\mysql-noctua\my.ini'
sc.exe config MySQLNoctua start= auto
net start MySQLNoctua
```

## 2. Configurar la aplicacion

Copia la plantilla y ajusta usuario, clave y puerto:

```bash
copy src\main\resources\application.properties.example src\main\resources\application.properties
```

`application.properties` no se versiona. La plantilla de entrega es
`application.properties.example`.

## 3. Compilar y ejecutar

Desde `C:\TRABAJOS JAVA` (el wrapper vive en `talleres-java`, no hay `mvn` en el PATH):

```bash
talleres-java\mvnw.cmd -f discoteca\pom.xml clean package
talleres-java\mvnw.cmd -f discoteca\pom.xml spring-boot:run
```

O directo con el jar:

```bash
java -jar discoteca\target\discoteca-1.0.0.jar
```

Abrir <http://localhost:8090>.

## 4. Primer uso

1. Como la base no tiene usuarios, `/` muestra el enlace
   **Registrar al propietario del club**.
2. Crea la cuenta del propietario (esa ruta se deshabilita en cuanto existe un usuario).
3. Entra con esa cuenta y crea el resto del personal en **Usuarios**.
4. Crea los eventos en **Eventos**.

Cuentas creadas durante la verificacion local (solo existen en esta base, no en el
codigo). Cambialas o desactivalas antes de una entrega:

| Usuario | Clave | Rol |
|---|---|---|
| `propietario` | `Noctua#2026` | Propietario / Administrador |
| `taquilla1` | `Taquilla#2026` | Taquilla |
| `seguridad1` | `Seguridad#2026` | Seguridad |

## Funcionalidades del Sprint 1

- **Autenticacion**: ingreso, salida, registro inicial del propietario, cambio de
  clave, PBKDF2 con salt, rotacion de sesion y token CSRF en todos los POST.
- **Usuarios**: alta, edicion, asignacion de los cinco roles, activacion y baja
  logica, con proteccion del ultimo propietario.
- **Eventos**: alta, edicion, consulta, detalle con aforo disponible y borrado
  condicionado a que no existan dependencias.
- **Panel mosaico**: tarjetas distintas por rol, indicadores reales y lista de
  eventos proximos.
- **Diseno**: tema oscuro `#101012`, acento neon `#FF1744`, Bootstrap e iconos
  servidos localmente, confirmaciones con modal y avisos flash.

## Funcionalidades del Sprint 2

- **Clientes**: alta y edicion con documento unico, busqueda por nombre/apellido/
  documento, baja logica y listado con estado.
- **Reservas**: creacion con validacion de aforo y de reserva duplicada, detalle,
  confirmacion y cancelacion con liberacion de cupo.
- **Taquilla**: venta simulada de entradas al precio del evento, entradas de
  cortesia sin cobro, anulacion mientras esten vigentes y total recaudado.
- **Ingresos**: verificacion por codigo `RES-00001` / `ENT-00001` o por numero,
  bloqueo del doble ingreso, cambio de estado (UTILIZADA / INGRESADA) e historial
  filtrable por evento.
- **Integridad**: `OperacionDao` ejecuta reservas, ventas, anulaciones e ingresos
  en una transaccion con bloqueo pesimista del evento o del documento.

## Pendiente (Sprint 3)

Productos, inventario, ventas simuladas con descuento de stock, turnos con
apertura/cierre de caja, incidencias y reportes. El panel los muestra como
"en construccion" para no dejar enlaces muertos.

Mientras el modulo de turnos no exista (Sprint 3), las ventas de taquilla se
registran sin turno asociado y no aplican aun la regla "sin turno abierto no se
opera". Esa regla entra junto con la apertura y el cierre de turno.

## Estructura

```
discoteca/
├── pom.xml
├── mvnw, mvnw.cmd, .mvn/
├── iniciar-bd.cmd
├── docs/
│   ├── 01-requisitos.md
│   ├── 02-permisos.md
│   ├── 03-modelo-er.md
│   ├── 04-arquitectura.md
│   ├── 05-sprints.md
│   ├── 06-pruebas-sprint1.md
│   ├── 07-pruebas-sprint2.md
│   ├── 08-guion-sprint2.md
│   └── schema.sql
└── src/
    ├── main/java/com/discoteca/gestion/
    │   ├── DiscotecaApplication.java
    │   ├── config/       WebConfig, CatalogosIniciales
    │   ├── controller/   Auth, Dashboard, Usuario, Evento, Cliente, Reserva, Taquilla, Ingreso
    │   ├── dao/          OperacionDao, OperacionException
    │   ├── entity/       13 entidades + enums
    │   ├── repository/   12 repositorios JPA
    │   ├── security/     SesionUsuario, RolPermitido, AuthInterceptor, CabecerasSeguridadFilter
    │   └── util/         ClaveUtil, CodigoUtil
    ├── main/resources/
    │   ├── application.properties(.example), banner.txt
    │   ├── static/       css, js, img, vendor (Bootstrap + iconos)
    │   └── templates/    index, auth, dashboard, usuarios, eventos, clientes,
    │                     reservas, taquilla, ingresos, error, fragments
    └── test/java/com/discoteca/gestion/  ClaveUtilTest, CatalogoRolesTest, CodigoUtilTest, CabecerasSeguridadFilterTest
```

## Restricciones respetadas

- Sin capa service: los controladores usan repositorios y, para operaciones
  compuestas, un DAO transaccional.
- Sin API REST: solo `@Controller` con vistas Thymeleaf y POST + redirect.
- Sin JSP, sin H2, sin MongoDB, sin microservicios, sin pagos reales.
- Sin datos de demostracion: solo el catalogo de los cinco roles.

## Problemas comunes

| Sintoma | Causa / solucion |
|---|---|
| `Communications link failure` | El servicio esta detenido: ejecuta `iniciar-bd.cmd` o `net start MySQLNoctua` como administrador |
| `Access denied for user 'discoteca_app'` | Usuario o clave distintos a los de `application.properties` |
| El enlace de registro inicial no aparece | Ya existe al menos un usuario en la base |
| `Table 'discoteca.usuario' doesn't exist` | Revisa `spring.jpa.hibernate.ddl-auto=update` y los permisos del usuario |


## Sprint 3 integrado
Se incorporan inventario, ventas simuladas, turnos, incidencias y reportes por turno. Consulta `docs/09-sprint3-entrega.md` para la matriz de permisos y las pruebas manuales HU-05, HU-06, HU-07, HU-11 y HU-12. El puerto configurado para esta copia es 8091 y MySQL local usa 3306; ajusta usuario y contraseña en `src/main/resources/application.properties` según tu instalación. No se cargan registros de demostración.
