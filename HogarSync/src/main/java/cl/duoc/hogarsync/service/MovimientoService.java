package cl.duoc.hogarsync.service;

import cl.duoc.hogarsync.dao.MovimientoDAO;
import cl.duoc.hogarsync.model.EstadoMovimiento;
import cl.duoc.hogarsync.model.GastoFijo;
import cl.duoc.hogarsync.model.GastoVariable;
import cl.duoc.hogarsync.model.Ingreso;
import cl.duoc.hogarsync.model.Movimiento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Reglas de negocio de los movimientos. Los controladores JavaFX solo llaman a esta clase
 * y esta clase usa el DAO; así la lógica no queda mezclada con la interfaz gráfica.
 */
public class MovimientoService {

    public static final int MAX_HISTORICO_POR_INTEGRANTE = 20;
    public static final int MAX_GASTOS_FIJOS_ABIERTOS = 6;
    public static final int MAX_GASTOS_VARIABLES_ABIERTOS = 15;
    public static final int MAX_INGRESOS_ABIERTOS = 8;

    private final MovimientoDAO movimientoDAO;

    public MovimientoService(MovimientoDAO movimientoDAO) {
        this.movimientoDAO = movimientoDAO;
    }

    /** Devuelve todos los movimientos o, si hay texto, los que coinciden por código, RUT o nombre. */
    public List<Movimiento> listar(String texto) {
        if (texto == null || texto.isBlank()) {
            return movimientoDAO.obtenerTodos();
        }
        return movimientoDAO.buscar(texto.trim());
    }

    public boolean esEditable(Movimiento movimiento) {
        return movimiento != null && !EstadoMovimiento.CERRADO.equals(movimiento.getEstado());
    }

    /** Registra un movimiento nuevo (siempre en estado Pendiente). */
    public void registrar(Movimiento nuevo) {
        nuevo.setEstado(EstadoMovimiento.PENDIENTE);
        validar(nuevo);

        String rut = nuevo.getIntegrante().getRut();
        if (movimientoDAO.contarPorIntegrante(rut) >= MAX_HISTORICO_POR_INTEGRANTE) {
            throw new IllegalArgumentException("El integrante ya tiene " + MAX_HISTORICO_POR_INTEGRANTE
                    + " movimientos históricos (máximo permitido).");
        }
        int maximo = maximoAbiertos(nuevo);
        if (movimientoDAO.contarAbiertosPorTipo(nuevo.getTipo()) >= maximo) {
            throw new IllegalArgumentException("No hay cupos disponibles: ya existen " + maximo + " "
                    + nombrePlural(nuevo) + " abiertos (máximo permitido).");
        }
        movimientoDAO.insertar(nuevo);
    }

    /** Modifica un movimiento existente conservando su código y su estado actual. */
    public void modificar(Movimiento original, Movimiento nuevo) {
        if (original == null) {
            throw new IllegalArgumentException("No hay un movimiento seleccionado para modificar.");
        }
        if (!esEditable(original)) {
            throw new IllegalArgumentException("Un movimiento Cerrado no se puede editar.");
        }
        nuevo.setCodigo(original.getCodigo());
        nuevo.setEstado(original.getEstado());
        validar(nuevo);
        movimientoDAO.actualizar(nuevo);
    }

    public void eliminar(Movimiento movimiento) {
        if (movimiento == null) {
            throw new IllegalArgumentException("Selecciona un movimiento.");
        }
        if (!esEditable(movimiento)) {
            throw new IllegalArgumentException("Un movimiento Cerrado no se puede eliminar.");
        }
        movimientoDAO.eliminar(movimiento.getCodigo());
    }

    /**
     * Avanza el movimiento al siguiente estado (Pendiente, Pagado, Conciliado, Cerrado).
     * Un gasto fijo que deja de estar Pendiente debe tener fecha de pago: si no la tiene, se usa la de hoy.
     * Si la base de datos rechaza el cambio, el objeto vuelve a su estado anterior.
     */
    public String avanzarEstado(Movimiento movimiento) {
        if (movimiento == null) {
            throw new IllegalArgumentException("Selecciona un movimiento.");
        }
        String estadoAnterior = movimiento.getEstado();
        LocalDate pagoAnterior = movimiento instanceof GastoFijo fijo ? fijo.getFechaPago() : null;
        try {
            String siguiente = EstadoMovimiento.siguiente(estadoAnterior);
            movimiento.setEstado(siguiente);
            if (movimiento instanceof GastoFijo fijo && fijo.getFechaPago() == null) {
                fijo.setFechaPago(LocalDate.now());
            }
            movimientoDAO.actualizar(movimiento);
            return siguiente;
        } catch (RuntimeException e) {
            movimiento.setEstado(estadoAnterior);
            if (movimiento instanceof GastoFijo fijo) {
                fijo.setFechaPago(pagoAnterior);
            }
            throw e;
        }
    }

    /** Valida los datos del movimiento según su tipo. */
    public void validar(Movimiento m) {
        if (m.getDescripcion() == null || m.getDescripcion().isBlank()) {
            throw new IllegalArgumentException("Completa la descripción.");
        }
        if (m.getDescripcion().length() > 200) {
            throw new IllegalArgumentException("La descripción no puede superar los 200 caracteres.");
        }
        if (m.getFecha() == null) {
            throw new IllegalArgumentException("Selecciona la fecha.");
        }
        if (m.getIntegrante() == null) {
            throw new IllegalArgumentException("Selecciona un integrante.");
        }
        if (m.getMontoBase() == null || m.getMontoBase().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor que cero.");
        }

        if (m instanceof GastoFijo fijo) {
            if (fijo.getDiaVencimiento() < 1 || fijo.getDiaVencimiento() > 31) {
                throw new IllegalArgumentException("El día de vencimiento debe estar entre 1 y 31.");
            }
            if (fijo.getTipoCuenta() == null || fijo.getTipoCuenta().isBlank()) {
                throw new IllegalArgumentException("Selecciona el tipo de cuenta.");
            }
            boolean pendiente = EstadoMovimiento.PENDIENTE.equals(fijo.getEstado());
            if (pendiente && fijo.getFechaPago() != null) {
                throw new IllegalArgumentException("La fecha de pago debe quedar vacía mientras el gasto fijo esté Pendiente.");
            }
            if (!pendiente && fijo.getFechaPago() == null) {
                throw new IllegalArgumentException("Indica la fecha en que se pagó el gasto fijo.");
            }
        } else if (m instanceof GastoVariable variable) {
            if (variable.getMedioPago() == null || variable.getMedioPago().isBlank()) {
                throw new IllegalArgumentException("Selecciona el medio de pago.");
            }
            if (variable.getCuotas() < 1 || variable.getCuotas() > 12) {
                throw new IllegalArgumentException("Las cuotas deben estar entre 1 y 12.");
            }
        } else if (m instanceof Ingreso ingreso) {
            if (ingreso.getOrigen() == null || ingreso.getOrigen().isBlank()
                    || ingreso.getPeriodicidad() == null || ingreso.getPeriodicidad().isBlank()) {
                throw new IllegalArgumentException("Selecciona origen y periodicidad del ingreso.");
            }
        }
    }

    private int maximoAbiertos(Movimiento m) {
        if (m instanceof GastoFijo) return MAX_GASTOS_FIJOS_ABIERTOS;
        if (m instanceof GastoVariable) return MAX_GASTOS_VARIABLES_ABIERTOS;
        return MAX_INGRESOS_ABIERTOS;
    }

    private String nombrePlural(Movimiento m) {
        if (m instanceof GastoFijo) return "gastos fijos";
        if (m instanceof GastoVariable) return "gastos variables";
        return "ingresos";
    }
}
