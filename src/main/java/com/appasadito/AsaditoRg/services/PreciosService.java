package com.appasadito.AsaditoRg.services;

import com.appasadito.AsaditoRg.dtos.ProductoPrecioDTO;
import com.appasadito.AsaditoRg.modelos.*;
import com.appasadito.AsaditoRg.repositorios.PreciosRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class PreciosService {
    @Autowired private PreciosRepository precios;

    public List<ProductoPrecioDTO> obtenerUltimosPrecios() {
        Map<Integer, ProductoPrecioDTO> grupos = new LinkedHashMap<>();
        for (Precios p : precios.obtenerUltimosPrecios()) {
            Sucursal s = p.getSucursal();
            int clave = s == null ? -p.getLocal().getId() : s.getId();
            String nombre = s == null ? p.getLocal().getNombre() : s.getNombre();
            ProductoPrecioDTO grupo = grupos.computeIfAbsent(clave, id ->
                    new ProductoPrecioDTO(nombre, new ArrayList<>()));
            if (s != null) grupo.setSucursalId(s.getId());
            grupo.getProductos().add(new ProductoPrecioDTO.ProductoPrecio(
                    p.getProducto().getNombre(), p.getPrecio(), p.getFecha()));
        }
        return new ArrayList<>(grupos.values());
    }
}
