package com.discoteca.gestion.repository;
import com.discoteca.gestion.entity.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.List;
import java.util.Optional;
public interface ProductoRepository extends JpaRepository<Producto, Long> {
    List<Producto> findAllByActivoTrueOrderByNombreAsc();
    List<Producto> findAllByOrderByNombreAsc();
    long countByActivoTrueAndStockGreaterThan(int stock);
    @Query("select count(p) from Producto p where p.activo = true and p.stock <= p.stockMinimo") long contarStockBajo();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Producto p where p.id = :id")
    Optional<Producto> buscarParaActualizar(@Param("id") Long id);
}
