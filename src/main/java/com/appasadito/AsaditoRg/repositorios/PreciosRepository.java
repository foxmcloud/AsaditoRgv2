package com.appasadito.AsaditoRg.repositorios;

import com.appasadito.AsaditoRg.modelos.Precios;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.time.LocalDate;
import java.util.List;

public interface PreciosRepository extends JpaRepository<Precios, Integer> {
    @Query("SELECT p FROM Precios p LEFT JOIN p.sucursal s WHERE p.activo = true AND p.local.activo = true "
            + "AND p.producto.activo = true AND (s IS NULL OR s.activa = true) AND p.fecha <= CURRENT_DATE "
            + "AND NOT EXISTS (SELECT p2.id FROM Precios p2 WHERE p2.activo = true AND p2.producto = p.producto "
            + "AND p2.local = p.local AND (p2.sucursal = p.sucursal OR (p2.sucursal IS NULL AND p.sucursal IS NULL)) "
            + "AND p2.fecha <= CURRENT_DATE AND (p2.fecha > p.fecha OR (p2.fecha = p.fecha AND p2.id > p.id))) "
            + "ORDER BY p.local.nombre, s.id, p.producto.nombre")
    List<Precios> obtenerUltimosPrecios();

    Precios findFirstBySucursal_IdAndProducto_IdAndActivoTrueAndFechaLessThanEqualOrderByFechaDescIdDesc(
            int sucursalId, int productoId, LocalDate fecha);
}
