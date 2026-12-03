package com.discoteca.gestion.repository;
import com.discoteca.gestion.entity.EstadoTurno;
import com.discoteca.gestion.entity.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface TurnoRepository extends JpaRepository<Turno, Long> {
    Optional<Turno> findByEstado(EstadoTurno estado);
    boolean existsByEstado(EstadoTurno estado);
    List<Turno> findTop20ByOrderByFechaAperturaDesc();
}
