package ec.espe.textiles.inventario.controlador;

import ec.espe.textiles.inventario.modelo.Producto;
import ec.espe.textiles.inventario.repositorio.ProductoRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

// Responde en http://localhost:8082/productos
@RestController
@RequestMapping("/productos")
public class ProductoController {

    private final ProductoRepository repositorio;

    public ProductoController(ProductoRepository repositorio) {
        this.repositorio = repositorio;
    }

    // Lista todo el catálogo
    @GetMapping
    public List<Producto> listar() {
        return repositorio.findAll();
    }

    // Un solo producto, por ejemplo /productos/COB-02
    @GetMapping("/{id}")
    public ResponseEntity<Producto> buscar(@PathVariable String id) {
        return repositorio.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}