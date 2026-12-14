package cl.duoc.hogarsync.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class Ingreso extends Movimiento implements Reportable {
    private String origen;
    private String periodicidad;

    public Ingreso(String codigo, String descripcion, LocalDate fecha, BigDecimal montoBase,
                   String estado, Integrante integrante, String origen, String periodicidad) {
        super(codigo, descripcion, fecha, montoBase, estado, integrante);
        this.origen = origen;
        this.periodicidad = periodicidad;
    }

    @Override
    public BigDecimal calcularMontoFinal() {
        return getMontoBase().multiply(new BigDecimal("0.90")).setScale(0, RoundingMode.HALF_UP);
    }

    public BigDecimal calcularAhorro() {
        return getMontoBase().multiply(new BigDecimal("0.10")).setScale(0, RoundingMode.HALF_UP);
    }

    @Override
    public String generarResumen() {
        return "Ingreso de " + origen + ", periodicidad " + periodicidad
                + ". Ahorro: " + calcularAhorro() + "; disponible: " + calcularMontoFinal() + ".";
    }

    @Override
    public String getTipo() { return "INGRESO"; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public String getPeriodicidad() { return periodicidad; }
    public void setPeriodicidad(String periodicidad) { this.periodicidad = periodicidad; }
}
