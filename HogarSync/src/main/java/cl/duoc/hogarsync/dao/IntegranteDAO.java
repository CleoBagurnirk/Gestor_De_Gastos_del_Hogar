package cl.duoc.hogarsync.dao;

import cl.duoc.hogarsync.model.Integrante;
import java.util.List;

public interface IntegranteDAO {
    void insertar(Integrante integrante);
    List<Integrante> obtenerTodos();
    Integrante buscarPorRut(String rut);
    void actualizar(Integrante integrante);
    void eliminar(String rut);
}
