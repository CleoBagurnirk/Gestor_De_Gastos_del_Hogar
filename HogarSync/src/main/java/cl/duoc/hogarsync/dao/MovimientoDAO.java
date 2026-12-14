package cl.duoc.hogarsync.dao;

import cl.duoc.hogarsync.model.Movimiento;
import java.util.List;

public interface MovimientoDAO {
    void insertar(Movimiento movimiento);
    List<Movimiento> obtenerTodos();
    List<Movimiento> buscar(String texto);
    void actualizar(Movimiento movimiento);
    void eliminar(String codigo);
    boolean existeCodigo(String codigo);
    int contarPorIntegrante(String rut);
    int contarAbiertosPorTipo(String tipo);
}
