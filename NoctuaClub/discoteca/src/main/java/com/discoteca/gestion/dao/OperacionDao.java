package com.discoteca.gestion.dao;

import com.discoteca.gestion.entity.Cliente;
import com.discoteca.gestion.entity.Entrada;
import com.discoteca.gestion.entity.EstadoEntrada;
import com.discoteca.gestion.entity.EstadoEvento;
import com.discoteca.gestion.entity.EstadoReserva;
import com.discoteca.gestion.entity.Evento;
import com.discoteca.gestion.entity.RegistroIngreso;
import com.discoteca.gestion.entity.Reserva;
import com.discoteca.gestion.entity.TipoEntrada;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Turno;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Operaciones compuestas del Sprint 2: reservas, venta de entradas e ingreso.
 *
 * <p>Todas las escrituras se ejecutan dentro de una transaccion y bloquean el
 * registro critico con {@link LockModeType#PESSIMISTIC_WRITE}: el evento para
 * el control de aforo y la reserva/entrada para impedir el doble ingreso cuando
 * dos usuarios de taquilla trabajan a la vez.</p>
 *
 * <p>No es una capa service: es el DAO transaccional previsto por el diseno.
 * Los controladores lo llaman directamente igual que a un repositorio.</p>
 */
@Repository
public class OperacionDao {

    /** Estados de reserva que ocupan aforo. */
    public static final List<EstadoReserva> RESERVAS_QUE_OCUPAN =
            List.of(EstadoReserva.PENDIENTE, EstadoReserva.CONFIRMADA, EstadoReserva.INGRESADA);

    /** Estados de entrada que ocupan aforo. */
    public static final List<EstadoEntrada> ENTRADAS_QUE_OCUPAN =
            List.of(EstadoEntrada.VIGENTE, EstadoEntrada.UTILIZADA);

    @PersistenceContext
    private EntityManager em;

    // ==================================================================
    //  Reservas
    // ==================================================================

    @Transactional
    public Reserva crearReserva(Long clienteId, Long eventoId, int personas,
                                String observaciones, Long usuarioId) {
        Evento evento = bloquearEvento(eventoId);
        validarEventoParaOperar(evento);

        Cliente cliente = clienteId == null ? null : em.find(Cliente.class, clienteId);
        if (cliente == null) {
            throw new OperacionException("El cliente seleccionado no existe.");
        }
        if (!cliente.isActivo()) {
            throw new OperacionException("El cliente esta inactivo: activalo antes de registrar una reserva.");
        }
        if (personas < 1) {
            throw new OperacionException("La reserva debe ser para al menos una persona.");
        }

        Long vigentes = em.createQuery("""
                        select count(r)
                        from Reserva r
                        where r.cliente.id = :cliente
                          and r.evento.id = :evento
                          and r.estado <> :cancelada
                        """, Long.class)
                .setParameter("cliente", clienteId)
                .setParameter("evento", eventoId)
                .setParameter("cancelada", EstadoReserva.CANCELADA)
                .getSingleResult();
        if (vigentes != null && vigentes > 0) {
            throw new OperacionException(
                    "El cliente ya tiene una reserva vigente para este evento. Cancela la anterior antes de crear otra.");
        }

        long disponible = disponible(evento);
        if (personas > disponible) {
            throw new OperacionException("No hay aforo suficiente: solo quedan "
                    + disponible + " cupos para este evento.");
        }

        Reserva reserva = new Reserva();
        reserva.setCliente(cliente);
        reserva.setEvento(evento);
        reserva.setCantidadPersonas(personas);
        reserva.setObservaciones(limpiar(observaciones));
        reserva.setEstado(EstadoReserva.PENDIENTE);
        reserva.setFechaReserva(LocalDateTime.now());
        reserva.setRegistradaPor(usuario(usuarioId));
        em.persist(reserva);
        return reserva;
    }

    @Transactional
    public Reserva confirmarReserva(Long reservaId) {
        Reserva reserva = bloquearReserva(reservaId);
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new OperacionException("La reserva esta cancelada: no se puede confirmar.");
        }
        if (reserva.getEstado() == EstadoReserva.INGRESADA) {
            throw new OperacionException("El cliente ya ingreso con esta reserva.");
        }
        if (reserva.getEstado() == EstadoReserva.CONFIRMADA) {
            throw new OperacionException("La reserva ya estaba confirmada.");
        }
        reserva.setEstado(EstadoReserva.CONFIRMADA);
        return reserva;
    }

    @Transactional
    public Reserva cancelarReserva(Long reservaId) {
        Reserva reserva = bloquearReserva(reservaId);
        if (reserva.getEstado() == EstadoReserva.INGRESADA) {
            throw new OperacionException("El cliente ya ingreso con esta reserva: no se puede cancelar.");
        }
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new OperacionException("La reserva ya estaba cancelada.");
        }
        reserva.setEstado(EstadoReserva.CANCELADA);
        return reserva;
    }

    // ==================================================================
    //  Taquilla
    // ==================================================================

    @Transactional
    public Entrada venderEntradas(Long eventoId, Long clienteId, int cantidad,
                                  boolean cortesia, Long usuarioId) {
        Evento evento = bloquearEvento(eventoId);
        validarEventoParaOperar(evento);

        if (cantidad < 1) {
            throw new OperacionException("La cantidad de entradas debe ser mayor que cero.");
        }
        if (cantidad > 1000) {
            throw new OperacionException("La cantidad maxima por venta es 1000 entradas.");
        }

        long disponible = disponible(evento);
        if (cantidad > disponible) {
            throw new OperacionException("No hay aforo suficiente: solo quedan "
                    + disponible + " cupos para este evento.");
        }

        Cliente cliente = null;
        if (clienteId != null) {
            cliente = em.find(Cliente.class, clienteId);
            if (cliente == null) {
                throw new OperacionException("El cliente seleccionado no existe.");
            }
            if (!cliente.isActivo()) {
                throw new OperacionException("El cliente esta inactivo: no se le pueden emitir entradas.");
            }
        }

        BigDecimal precio = cortesia ? BigDecimal.ZERO
                : (evento.getPrecioEntrada() == null ? BigDecimal.ZERO : evento.getPrecioEntrada());

        Turno turnoActivo = em.createQuery("select t from Turno t where t.estado = :estado", Turno.class)
                .setParameter("estado", EstadoTurno.ABIERTO).setMaxResults(1).getResultStream()
                .findFirst().orElse(null);
        if (turnoActivo == null) {
            throw new OperacionException("Debe existir un turno abierto para vender entradas.");
        }

        Entrada entrada = new Entrada();
        entrada.setTurno(turnoActivo);
        entrada.setEvento(evento);
        entrada.setCliente(cliente);
        entrada.setTipo(cortesia ? TipoEntrada.CORTESIA : TipoEntrada.TAQUILLA);
        entrada.setCantidad(cantidad);
        entrada.setPrecioUnitario(precio);
        entrada.setTotal(precio.multiply(BigDecimal.valueOf(cantidad)));
        entrada.setEstado(EstadoEntrada.VIGENTE);
        entrada.setEmitidaPor(usuario(usuarioId));
        entrada.setEmitidaEn(LocalDateTime.now());
        em.persist(entrada);
        return entrada;
    }

    @Transactional
    public Entrada anularEntrada(Long entradaId) {
        Entrada entrada = bloquearEntrada(entradaId);
        if (entrada.getEstado() == EstadoEntrada.UTILIZADA) {
            throw new OperacionException("La entrada ya fue utilizada: no se puede anular.");
        }
        if (entrada.getEstado() == EstadoEntrada.ANULADA) {
            throw new OperacionException("La entrada ya estaba anulada.");
        }
        entrada.setEstado(EstadoEntrada.ANULADA);
        return entrada;
    }

    // ==================================================================
    //  Control de ingreso
    // ==================================================================

    @Transactional
    public RegistroIngreso registrarIngresoPorReserva(Long reservaId, Long usuarioId) {
        Reserva reserva = bloquearReserva(reservaId);

        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new OperacionException("La reserva esta cancelada: no permite el ingreso.");
        }
        if (reserva.getEstado() == EstadoReserva.INGRESADA) {
            throw new OperacionException("Esta reserva ya tiene un ingreso registrado.");
        }
        if (reserva.getEstado() == EstadoReserva.PENDIENTE) {
            throw new OperacionException("La reserva esta pendiente: confirmala antes de registrar el ingreso.");
        }
        Long existentes = em.createQuery(
                        "select count(i) from RegistroIngreso i where i.reserva.id = :id", Long.class)
                .setParameter("id", reservaId)
                .getSingleResult();
        if (existentes != null && existentes > 0) {
            throw new OperacionException("Esta reserva ya tiene un ingreso registrado.");
        }

        RegistroIngreso ingreso = new RegistroIngreso();
        ingreso.setEvento(reserva.getEvento());
        ingreso.setReserva(reserva);
        ingreso.setTipo(TipoEntrada.RESERVA);
        ingreso.setPersonas(reserva.getCantidadPersonas());
        ingreso.setRegistradoPor(usuario(usuarioId));
        ingreso.setFechaHora(LocalDateTime.now());
        em.persist(ingreso);

        reserva.setEstado(EstadoReserva.INGRESADA);
        return ingreso;
    }

    @Transactional
    public RegistroIngreso registrarIngresoPorEntrada(Long entradaId, Long usuarioId) {
        Entrada entrada = bloquearEntrada(entradaId);

        if (entrada.getReserva() != null) {
            throw new OperacionException(
                    "Esta entrada pertenece a una reserva: registra el ingreso con el codigo de la reserva.");
        }
        if (entrada.getEstado() == EstadoEntrada.ANULADA) {
            throw new OperacionException("La entrada esta anulada: no permite el ingreso.");
        }
        if (entrada.getEstado() == EstadoEntrada.UTILIZADA) {
            throw new OperacionException("Esta entrada ya fue utilizada.");
        }
        Long existentes = em.createQuery(
                        "select count(i) from RegistroIngreso i where i.entrada.id = :id", Long.class)
                .setParameter("id", entradaId)
                .getSingleResult();
        if (existentes != null && existentes > 0) {
            throw new OperacionException("Esta entrada ya tiene un ingreso registrado.");
        }

        RegistroIngreso ingreso = new RegistroIngreso();
        ingreso.setEvento(entrada.getEvento());
        ingreso.setEntrada(entrada);
        ingreso.setTipo(entrada.getTipo());
        ingreso.setPersonas(entrada.getCantidad());
        ingreso.setRegistradoPor(usuario(usuarioId));
        ingreso.setFechaHora(LocalDateTime.now());
        em.persist(ingreso);

        entrada.setEstado(EstadoEntrada.UTILIZADA);
        return ingreso;
    }

    // ==================================================================
    //  Apoyo interno
    // ==================================================================

    private Evento bloquearEvento(Long eventoId) {
        if (eventoId == null) {
            throw new OperacionException("Debe seleccionar un evento.");
        }
        Evento evento = em.find(Evento.class, eventoId, LockModeType.PESSIMISTIC_WRITE);
        if (evento == null) {
            throw new OperacionException("El evento seleccionado ya no existe.");
        }
        return evento;
    }

    private Reserva bloquearReserva(Long reservaId) {
        if (reservaId == null) {
            throw new OperacionException("Debe indicar la reserva.");
        }
        Reserva reserva = em.find(Reserva.class, reservaId, LockModeType.PESSIMISTIC_WRITE);
        if (reserva == null) {
            throw new OperacionException("La reserva no existe.");
        }
        return reserva;
    }

    private Entrada bloquearEntrada(Long entradaId) {
        if (entradaId == null) {
            throw new OperacionException("Debe indicar la entrada.");
        }
        Entrada entrada = em.find(Entrada.class, entradaId, LockModeType.PESSIMISTIC_WRITE);
        if (entrada == null) {
            throw new OperacionException("La entrada no existe.");
        }
        return entrada;
    }

    private void validarEventoParaOperar(Evento evento) {
        if (evento.getEstado() == EstadoEvento.CANCELADO) {
            throw new OperacionException("El evento esta cancelado: no admite reservas ni ventas.");
        }
        if (evento.getEstado() == EstadoEvento.FINALIZADO) {
            throw new OperacionException("El evento ya finalizo: no admite reservas ni ventas.");
        }
        if (evento.getFecha() != null && evento.getFecha().isBefore(LocalDate.now())) {
            throw new OperacionException("El evento ya paso: no admite reservas ni ventas.");
        }
    }

    private long disponible(Evento evento) {
        return Math.max(0, evento.getAforo() - ocupado(evento.getId()));
    }

    /** Personas que ocupan aforo: reservas vigentes + entradas sin reserva vigentes o usadas. */
    public long ocupado(Long eventoId) {
        Long porReservas = em.createQuery("""
                        select coalesce(sum(r.cantidadPersonas), 0)
                        from Reserva r
                        where r.evento.id = :evento
                          and r.estado in :estados
                        """, Long.class)
                .setParameter("evento", eventoId)
                .setParameter("estados", RESERVAS_QUE_OCUPAN)
                .getSingleResult();

        Long porEntradas = em.createQuery("""
                        select coalesce(sum(e.cantidad), 0)
                        from Entrada e
                        where e.evento.id = :evento
                          and e.reserva is null
                          and e.estado in :estados
                        """, Long.class)
                .setParameter("evento", eventoId)
                .setParameter("estados", ENTRADAS_QUE_OCUPAN)
                .getSingleResult();

        long reservas = porReservas == null ? 0 : porReservas;
        long entradas = porEntradas == null ? 0 : porEntradas;
        return reservas + entradas;
    }

    public long disponibleDeEvento(Evento evento) {
        return Math.max(0, evento.getAforo() - ocupado(evento.getId()));
    }

    private Usuario usuario(Long usuarioId) {
        return usuarioId == null ? null : em.find(Usuario.class, usuarioId);
    }

    private static String limpiar(String valor) {
        if (valor == null) {
            return null;
        }
        String texto = valor.trim();
        return texto.isEmpty() ? null : texto;
    }
}
