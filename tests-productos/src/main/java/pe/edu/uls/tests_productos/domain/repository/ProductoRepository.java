package pe.edu.uls.tests_productos.domain.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import pe.edu.uls.tests_productos.domain.entity.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    List<Producto> findByCategoria(String categoria);

    List<Producto> findByCategoriaIgnoreCase(String categoria);

    List<Producto> findByTipoUsoIgnoreCaseOrderByIdAsc(String tipoUso);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, int id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Producto p WHERE p.id = :id")
    Optional<Producto> findByIdWithLock(@Param("id") Integer id);

    @Query("SELECT COUNT(adp) FROM AlquilerDetalleProducto adp WHERE adp.producto.id = :productoId")
    long contarUsosEnAlquileres(@Param("productoId") int productoId);

    @Query("SELECT COUNT(md) FROM MantenimientoDetalle md JOIN md.productos p WHERE p.id = :productoId")
    long contarUsosEnMantenimientos(@Param("productoId") int productoId);

    @Query("""
                SELECT DISTINCT p
                FROM AlquilerDetalle ad
                JOIN ad.productos adp
                JOIN adp.producto p
                JOIN ad.alquiler a
                WHERE a.fechaInicio >= :fechaInicio AND a.fechaFin <= :fechaFin
            """)
    List<Producto> findProductosAlquiladosEnRangoFechas(LocalDate fechaInicio, LocalDate fechaFin);
}
