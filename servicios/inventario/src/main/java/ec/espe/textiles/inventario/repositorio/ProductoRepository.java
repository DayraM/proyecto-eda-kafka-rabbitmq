package ec.espe.textiles.inventario.repositorio;

import ec.espe.textiles.inventario.modelo.Producto;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring escribe solo el código para leer y guardar productos
public interface ProductoRepository extends JpaRepository<Producto, String> {
}