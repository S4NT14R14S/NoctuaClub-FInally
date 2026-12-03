# Sprint 3 — Implementación y validación

## Historias implementadas
- HU-05: catálogo de productos, entradas/salidas/ajustes de inventario, ventas simuladas de barra, control de existencias y movimiento automático de salida. No hay pasarela ni procesamiento de pagos.
- HU-06: Seguridad registra incidencias únicamente con turno abierto; quedan asociadas al turno y al usuario. Propietario y Administrador de turno pueden revisarlas.
- HU-07: reporte por turno con reservas creadas en el intervalo, entradas emitidas en el turno, registros de acceso, ventas de barra e incidencias.
- HU-11: apertura/cierre de turno, responsable, marcas de tiempo y consolidado de ventas, entradas, ingresos e incidencias.
- HU-12: restricciones de acceso declaradas por rol en controladores y navegación condicional. AuthInterceptor exige sesión y CSRF y rechaza accesos directos no autorizados.

## Matriz de acceso del Sprint 3
| Función | Propietario | Admin. turno | Taquilla | Bartender | Seguridad |
|---|---:|---:|---:|---:|---:|
| Administrar catálogo y movimientos manuales | Sí | No | No | No | No |
| Consultar inventario | Sí | No | No | Sí | No |
| Registrar venta simulada | No | No | No | Sí | No |
| Abrir/cerrar turno y consultar reportes | Sí | Sí | No | No | No |
| Registrar incidencia | No | No | No | No | Sí |
| Revisar incidencia | Sí | Sí | No | No | No |

Los permisos de los módulos previos (eventos, reservas, taquilla, ingreso y usuarios) se mantienen en sus controladores originales.

## Pruebas manuales de aceptación
1. Iniciar sesión como Propietario; abrir `/turnos`; abrir un turno; verificar que queda activo.
2. Como Propietario, crear un producto y registrar entrada de existencias; verificar el stock y el movimiento.
3. Como Bartender, abrir `/ventas`; registrar cantidad válida; verificar total, detalle y descuento de stock.
4. Como Bartender, intentar vender más unidades que las existentes; el sistema debe rechazarlo sin cambiar stock.
5. Como Seguridad, abrir `/incidencias`; registrar una incidencia; verificar turno, usuario, gravedad y descripción.
6. Como Propietario o Administrador de turno, revisar la incidencia; verificar estado y usuario revisor.
7. Como Taquilla, intentar abrir `/turnos`, `/reportes/turno` o `/incidencias`; el sistema debe rechazar el acceso.
8. Como Bartender, intentar abrir `/turnos` o `/reportes/turno`; el sistema debe rechazar el acceso.
9. Como Propietario, consultar `/reportes/turno`; verificar reservas, entradas, ingresos, ventas e incidencias del periodo.
10. Cerrar el turno; comprobar hora de cierre y totales; verificar que no se puede registrar otra venta o incidencia hasta abrir un nuevo turno.
11. Repetir la revisión de navegación y acceso directo con los cinco roles. No crear cuentas ni registros de ejemplo en la base; generar los datos durante la demostración desde los formularios.

## Notas de cálculo
- Las ventas de barra y entradas quedan asociadas directamente al turno.
- Los ingresos de puerta se agrupan por su fecha y hora entre apertura y cierre del turno porque el modelo original `RegistroIngreso` no contiene una relación `turno_id`.
- Las reservas se agrupan por fecha de creación dentro del intervalo del turno, dado que `Reserva` tampoco contiene `turno_id`. El reporte identifica ese criterio temporal; no afirma una relación directa que no existe en el modelo.

## Ejecución
1. Crear la base MySQL vacía `discoteca` y configurar usuario/clave local en `application.properties`.
2. En Spring Tools, importar el proyecto como Existing Maven Project y ejecutar Maven > Update Project.
3. Ejecutar `DiscotecaApplication.java` como Spring Boot App.
4. Abrir `http://localhost:8091`.
5. Crear la primera cuenta Propietario desde la configuración inicial; después crear las demás cuentas desde Usuarios.

La validación final debe ejecutarse en el equipo del proyecto contra su instancia MySQL. La entrega no contiene datos semilla.
