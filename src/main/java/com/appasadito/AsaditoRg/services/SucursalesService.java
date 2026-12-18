package com.appasadito.AsaditoRg.services;

import com.appasadito.AsaditoRg.modelos.*;
import com.appasadito.AsaditoRg.repositorios.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SucursalesService {
    private final SucursalRepository sucursales;
    private final LocalesRepository locales;
    private final JdbcTemplate jdbc;

    public SucursalesService(SucursalRepository sucursales, LocalesRepository locales, JdbcTemplate jdbc) {
        this.sucursales = sucursales;
        this.locales = locales;
        this.jdbc = jdbc;
    }

    public Sucursal principal(Locales local) {
        Sucursal sucursal = sucursales.findByLocal_IdAndPrincipalTrue(local.getId())
                .orElseGet(() -> new Sucursal(local, true));
        sucursal.actualizar("", local.getDireccion(), local.getCoordenada_x(), local.getCoordenada_y());
        return sucursales.save(sucursal);
    }

    @Transactional
    public void migrar() {
        for (Locales local : locales.findAll()) {
            if (sucursales.findByLocal_IdAndPrincipalTrue(local.getId()).isEmpty()) principal(local);
        }
        jdbc.update("UPDATE precios SET sucursal_id = (SELECT id FROM sucursales s "
                + "WHERE s.local_id = precios.locales_id AND s.principal = true) WHERE sucursal_id IS NULL");
        jdbc.update("UPDATE presupuestos SET sucursal_id = (SELECT id FROM sucursales s "
                + "WHERE s.local_id = presupuestos.local_id AND s.principal = true) WHERE sucursal_id IS NULL");
    }

    // Los clientes anteriores a la migración envían solamente localId.
    public Sucursal resolver(Integer sucursalId, Integer localId) {
        if (sucursalId != null)
            return sucursales.findById(sucursalId).filter(Sucursal::isActiva)
                    .filter(s -> localId == null || s.getLocalId() == localId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sucursal no disponible"));
        if (localId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elegí una sucursal");
        Locales local = locales.findById(localId).filter(Locales::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Local no disponible"));
        return sucursales.findByLocal_IdAndPrincipalTrue(localId).orElseGet(() -> principal(local));
    }
}
