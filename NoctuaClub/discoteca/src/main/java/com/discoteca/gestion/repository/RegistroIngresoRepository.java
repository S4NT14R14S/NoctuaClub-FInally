package com.discoteca.gestion.repository;
import com.discoteca.gestion.entity.RegistroIngreso;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.time.LocalDateTime;
public interface RegistroIngresoRepository extends JpaRepository<RegistroIngreso, Long> {
    boolean existsByReservaId(Long reservaId);
    boolean existsByEntradaId(Long entradaId);
    boolean existsByEventoId(Long eventoId);
    List<RegistroIngreso> findByEventoIdOrderByFechaHoraDesc(Long eventoId);
    List<RegistroIngreso> findAllByOrderByFechaHoraDesc();
    long countByFechaHoraBetween(LocalDateTime inicio, LocalDateTime fin);
    List<RegistroIngreso> findByFechaHoraBetweenOrderByFechaHoraDesc(LocalDateTime inicio, LocalDateTime fin);
}
