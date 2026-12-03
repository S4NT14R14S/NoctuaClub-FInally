package com.discoteca.gestion.repository;

import com.discoteca.gestion.entity.Venta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    List<Venta> findTop20ByOrderByFechaHoraDesc();

    List<Venta> findByTurnoIdOrderByFechaHoraDesc(Long turnoId);

    @Query("select coalesce(sum(v.total), 0) from Venta v where v.turno.id = :turnoId")
    BigDecimal sumarTotalPorTurno(@Param("turnoId") Long turnoId);
}
