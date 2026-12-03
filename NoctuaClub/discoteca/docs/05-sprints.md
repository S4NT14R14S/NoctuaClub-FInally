# 05 - Plan de sprints y SDD

## Sprint 1 - Estructura y administracion (ENTREGADO)

| Historia | Como... | Quiero... | Para... |
|---|---|---|---|
| HU-01 | propietario | registrar mi cuenta la primera vez | administrar el club sin datos precargados |
| HU-02 | personal del club | iniciar y cerrar sesion | entrar solo a mis modulos |
| HU-03 | propietario | crear usuarios y asignarles rol | que cada area tenga su acceso |
| HU-04 | propietario | activar o desactivar cuentas | retirar personal sin borrar su historial |
| HU-05 | cualquier usuario | cambiar mi clave | proteger mi cuenta |
| HU-06 | propietario / adm. turno | crear y editar eventos con aforo | programar las noches del club |
| HU-07 | cualquier rol autorizado | ver eventos y aforo disponible | planificar la operacion |
| HU-08 | cualquier usuario | un panel distinto segun mi rol | llegar rapido a lo mio |

**Criterios de aceptacion verificados**

- `/registro-inicial` responde 302 a `/login` cuando ya existe un usuario.
- Un POST sin `_csrf` termina en `/acceso-denegado?motivo=csrf`.
- Taquilla recibe `/acceso-denegado` al pedir `/usuarios`.
- El propietario no puede desactivarse ni quitarse el rol.
- Un aforo de 0, una hora final anterior a la inicial o una fecha pasada no se guardan.
- Un evento repetido (nombre + fecha) no se guarda.
- Las claves en la tabla `usuario` empiezan por `pbkdf2$` y no contienen la clave.

## Sprint 2 - Operacion y reservas (ENTREGADO)

| Historia | Como... | Quiero... | Para... |
|---|---|---|---|
| HU-09 | taquilla / adm. turno | registrar clientes con documento unico | identificarlos en reservas e ingresos |
| HU-10 | adm. turno | crear reservas validando aforo y duplicados | no sobrevender una noche |
| HU-11 | adm. turno | confirmar y cancelar reservas | controlar el cupo real |
| HU-12 | taquilla | vender entradas simuladas y registrar cortesia | cobrar el acceso |
| HU-13 | seguridad / taquilla | confirmar el ingreso con reserva o entrada | impedir el doble acceso |
| HU-14 | seguridad / adm. turno | consultar el historial de ingresos | auditar la puerta |

**Criterios de aceptacion verificados**

- Un documento repetido no crea un segundo cliente.
- Una reserva duplicada (mismo cliente y evento con estado vigente) se rechaza.
- Una reserva o venta que supera el aforo disponible se rechaza con el numero de cupos.
- Confirmar dos veces la misma reserva informa que ya estaba confirmada.
- Una reserva cancelada libera cupo; una ingresada no se puede cancelar.
- La cortesia emite una entrada con total cero y tipo CORTESIA.
- El ingreso por entrada la marca UTILIZADA y no admite un segundo ingreso.
- El ingreso por reserva exige estado CONFIRMADA y la marca INGRESADA.
- Un codigo invalido o inexistente informa el motivo sin romper la pantalla.
- Taquilla no crea ni cancela reservas; seguridad solo consulta.

## Sprint 3 - Operaciones y cierre (PLANIFICADO)

- HU-15 Gestionar productos y existencias.
- HU-16 Registrar movimientos de inventario.
- HU-17 Registrar ventas simuladas descontando stock.
- HU-18 Abrir y cerrar turno con resumen.
- HU-19 Registrar y revisar incidencias.
- HU-20 Consultar reportes con datos reales.

Entregables tecnicos: `productos/`, `inventario/`, `ventas/`, `turnos/`,
`incidencias/`, `reportes/`, extension de `OperacionDao` para ventas y cierre,
pruebas funcionales y actualizacion de la documentacion.

## Ciclo SDD aplicado

Cada requisito recorre: definicion (RF) -> historia (HU) -> criterios de
aceptacion -> reglas de negocio -> diseno tecnico -> implementacion -> pruebas ->
validacion. El estado de cada RF esta en [`01-requisitos.md`](01-requisitos.md) y
la evidencia de pruebas en [`06-pruebas-sprint1.md`](06-pruebas-sprint1.md) y
[`07-pruebas-sprint2.md`](07-pruebas-sprint2.md).

No se implementa ningun modulo fuera del sprint aprobado: por eso el panel muestra
los modulos restantes como "en construccion" en lugar de enlaces vacios.
