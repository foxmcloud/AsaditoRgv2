package com.appasadito.AsaditoRg.repositorios;

import com.appasadito.AsaditoRg.modelos.Sucursal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface SucursalRepository extends JpaRepository<Sucursal, Integer> {
    Optional<Sucursal> findByLocal_IdAndPrincipalTrue(int localId);
    List<Sucursal> findByActivaTrueAndLocal_ActivoTrueOrderByLocal_NombreAscDireccionAsc();
}
