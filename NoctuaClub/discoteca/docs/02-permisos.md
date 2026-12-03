# 02 - Matriz de permisos

Cinco roles fijos definidos en `RolNombre`. La matriz se aplica en dos capas:

1. `AuthInterceptor` valida la sesion y la anotacion `@RolPermitido` de cada handler.
2. Cada controlador vuelve a validar reglas de pertenencia (por ejemplo, que un
   usuario no desactive su propia cuenta).

Leyenda: **T** acceso total · **L** solo lectura · **-** sin acceso.

| Modulo / accion | Propietario | Adm. turno | Taquilla | Bartender | Seguridad |
|---|:--:|:--:|:--:|:--:|:--:|
| Iniciar / cerrar sesion | T | T | T | T | T |
| Cambiar su propia clave | T | T | T | T | T |
| Registro inicial del propietario | T (1.ª vez) | - | - | - | - |
| Panel mosaico | T | T | T | T | T |
| Crear usuario / asignar rol | T | - | - | - | - |
| Editar / activar / desactivar usuarios | T | - | - | - | - |
| Crear y editar eventos | T | T | - | - | - |
| Consultar eventos y aforo | T | T | T | - | L |
| Eliminar evento sin dependencias | T | T | - | - | - |
| Crear y editar clientes | T | T | T | - | - |
| Buscar clientes | T | T | T | - | L |
| Crear, editar, cancelar reservas | T | T | - | - | - |
| Consultar reservas | T | T | T | - | L |
| Verificar reserva y confirmar ingreso | T | T | T | - | T |
| Vender entradas en taquilla | T | - | T | - | - |
| Entrada manual / cortesia | T | - | T | - | - |
| Listas e historial de ingreso | T | T | T | - | T |
| Crear y editar productos | T | - | - | L | - |
| Consultar existencias y movimientos | T | L | - | T | - |
| Entradas y salidas de inventario | T | - | - | T | - |
| Registrar ventas simuladas | T | - | - | T | - |
| Historial de ventas | T | L (su turno) | - | T (su turno) | - |
| Abrir y cerrar turno | T | T | - | - | - |
| Consultar turno activo | T | T | T | T | T |
| Registrar incidencia | T | T | - | - | T |
| Revisar incidencias / ver todas | T | T | - | - | - |
| Consultar sus propias incidencias | T | T | - | - | T |
| Reportes generales y cierres | T | L (su turno) | - | - | - |

## Reglas de proteccion adicionales (ya implementadas en S1 y S2)

- El propietario no puede desactivar su propia cuenta.
- El propietario no puede quitarse a si mismo el rol PROPIETARIO.
- El sistema no puede quedar sin ningun propietario activo.
- Un usuario inactivo no puede iniciar sesion (mismo mensaje que una clave erronea).
- Todas las peticiones POST exigen el token CSRF de la sesion.
- Seguridad consulta clientes, reservas e ingresos, pero no puede crear ni modificar
  (los metodos de escritura exigen `@RolPermitido` de propietario, administrador o
  taquilla). Taquilla no crea ni cancela reservas.
- Una reserva solo se puede confirmar o cancelar por propietario o administrador de turno.
