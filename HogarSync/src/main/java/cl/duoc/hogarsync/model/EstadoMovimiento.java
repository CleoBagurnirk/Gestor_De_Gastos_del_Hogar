package cl.duoc.hogarsync.model;

public class EstadoMovimiento {

    public static final String PENDIENTE = "Pendiente";
    public static final String PAGADO = "Pagado";
    public static final String CONCILIADO = "Conciliado";
    public static final String CERRADO = "Cerrado";

    public static String siguiente(String estadoActual) {
        if (PENDIENTE.equals(estadoActual)) {
            return PAGADO;
        } else if (PAGADO.equals(estadoActual)) {
            return CONCILIADO;
        } else if (CONCILIADO.equals(estadoActual)) {
            return CERRADO;
        } else {
            throw new IllegalStateException("El movimiento ya está Cerrado o tiene un estado inválido.");
        }
    }

    public static boolean esValido(String estado) {
        return PENDIENTE.equals(estado) || PAGADO.equals(estado)
                || CONCILIADO.equals(estado) || CERRADO.equals(estado);
    }
}
