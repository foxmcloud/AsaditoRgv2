package com.appasadito.AsaditoRg.controllers;

import com.appasadito.AsaditoRg.modelos.*;
import com.appasadito.AsaditoRg.repositorios.*;
import com.appasadito.AsaditoRg.services.MovimientosService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api")
public class SucursalesController {
    @Autowired private SucursalRepository sucursales;
    @Autowired private LocalesRepository locales;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private MovimientosService movimientos;

    @GetMapping("/sucursales")
    public List<Sucursal> listar() {
        return sucursales.findByActivaTrueAndLocal_ActivoTrueOrderByLocal_NombreAscDireccionAsc();
    }

    @PostMapping("/admin/sucursales")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Sucursal crear(@RequestParam int localId, @RequestParam String etiqueta, @RequestParam String direccion,
                          @RequestParam double latitud, @RequestParam double longitud, Authentication auth) {
        Locales local = locales.findById(localId).filter(Locales::isActivo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Local no disponible"));
        return guardar(new Sucursal(local, false), etiqueta, direccion, latitud, longitud, auth, "SUCURSAL_CREADA");
    }

    @PutMapping("/admin/sucursales/{id}")
    @Transactional
    public Sucursal editar(@PathVariable int id, @RequestParam String etiqueta, @RequestParam String direccion,
                           @RequestParam double latitud, @RequestParam double longitud, Authentication auth) {
        return guardar(buscar(id), etiqueta, direccion, latitud, longitud, auth, "SUCURSAL_MODIFICADA");
    }

    private Sucursal guardar(Sucursal s, String etiqueta, String direccion, double latitud, double longitud,
                             Authentication auth, String accion) {
        if (etiqueta.isBlank() || etiqueta.length() > 60 || direccion.isBlank() || direccion.length() > 200
                || !Double.isFinite(latitud) || !Double.isFinite(longitud)
                || Math.abs(latitud) > 90 || Math.abs(longitud) > 180)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Revisá la sucursal, dirección y coordenadas");
        s.actualizar(etiqueta, direccion, String.valueOf(latitud), String.valueOf(longitud));
        sucursales.saveAndFlush(s);
        registrar(s, auth, accion);
        return s;
    }

    @DeleteMapping("/admin/sucursales/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void eliminar(@PathVariable int id, Authentication auth) {
        Sucursal s = buscar(id);
        s.darDeBaja();
        registrar(s, auth, "SUCURSAL_ELIMINADA");
    }

    private Sucursal buscar(int id) {
        Sucursal s = sucursales.findById(id).filter(Sucursal::isActiva)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sucursal no disponible"));
        if (s.isPrincipal()) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Administrá la sede principal desde Locales");
        return s;
    }

    private void registrar(Sucursal s, Authentication auth, String accion) {
        movimientos.registrar(usuarios.findByEmail(auth.getName()), accion, "Sucursal", s.getId(), s.getNombre());
    }
}
