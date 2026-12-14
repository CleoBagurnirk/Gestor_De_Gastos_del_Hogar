package cl.duoc.hogarsync.service;

import cl.duoc.hogarsync.dao.IntegranteDAO;
import cl.duoc.hogarsync.model.Integrante;
import cl.duoc.hogarsync.util.Validaciones;

import java.util.List;

/** Reglas de negocio de los integrantes del hogar. */
public class IntegranteService {

    private final IntegranteDAO integranteDAO;

    public IntegranteService(IntegranteDAO integranteDAO) {
        this.integranteDAO = integranteDAO;
    }

    public List<Integrante> listar() {
        return integranteDAO.obtenerTodos();
    }

    /**
     * Valida y guarda un integrante. Si es nuevo se inserta; si no, se actualiza (el RUT no cambia).
     * @return el integrante guardado, con el RUT normalizado (12345678-9).
     */
    public Integrante guardar(String rut, String nombre, String telefono, boolean esNuevo) {
        String rutNormalizado = normalizarRut(rut);
        String nombreLimpio = nombre == null ? "" : nombre.trim();
        String telefonoLimpio = telefono == null ? "" : telefono.trim();

        if (!Validaciones.validarRut(rutNormalizado)) {
            throw new IllegalArgumentException("El RUT no es válido.");
        }
        if (nombreLimpio.isBlank()) {
            throw new IllegalArgumentException("Ingresa el nombre completo.");
        }
        if (nombreLimpio.length() > 120) {
            throw new IllegalArgumentException("El nombre no puede superar los 120 caracteres.");
        }
        if (!Validaciones.validarTelefono(telefonoLimpio)) {
            throw new IllegalArgumentException("El teléfono debe tener 9 dígitos.");
        }

        Integrante integrante = new Integrante(rutNormalizado, nombreLimpio, telefonoLimpio);
        if (esNuevo) {
            if (integranteDAO.buscarPorRut(rutNormalizado) != null) {
                throw new IllegalArgumentException("Ya existe un integrante con el RUT " + rutNormalizado + ".");
            }
            integranteDAO.insertar(integrante);
        } else {
            integranteDAO.actualizar(integrante);
        }
        return integrante;
    }

    public void eliminar(String rut) {
        if (rut == null || rut.isBlank()) {
            throw new IllegalArgumentException("Selecciona un integrante.");
        }
        integranteDAO.eliminar(rut);
    }

    /** Quita puntos y guion y vuelve a colocar el guion antes del dígito verificador. */
    public static String normalizarRut(String rut) {
        String limpio = rut == null ? "" : rut.replace(".", "").replace("-", "").trim().toUpperCase();
        if (limpio.length() > 1) {
            limpio = limpio.substring(0, limpio.length() - 1) + "-" + limpio.substring(limpio.length() - 1);
        }
        return limpio;
    }
}
