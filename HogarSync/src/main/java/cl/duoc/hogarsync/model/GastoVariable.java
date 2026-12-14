package cl.duoc.hogarsync.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class GastoVariable extends Movimiento implements Reportable {
    private String medioPago;
    private int cuotas;

    public GastoVariable(String codigo, String descripcion, LocalDate fecha, BigDecimal montoBase,
                         String estado, Integrante integrante, String medioPago, int cuotas) {
        super(codigo, descripcion, fecha, montoBase, estado, integrante);
        this.medioPago = medioPago;
        this.cuotas = cuotas;
    }

    @Override
    public BigDecimal calcularMontoFinal() {
        BigDecimal monto = getMontoBase();
        if ("Crédito".equalsIgnoreCase(medioPago)) {
            BigDecimal recargo = new BigDecimal("0.015").multiply(BigDecimal.valueOf(cuotas - 1L));
            monto = monto.multiply(BigDecimal.ONE.add(recargo));
        }
        return monto.setScale(0, RoundingMode.HALF_UP);
    }

    @Override
    public String generarResumen() {
        return "Gasto variable pagado con " + medioPago + " en " + cuotas + " cuota(s).";
    }

    @Override
    public String getTipo() { return "GASTO_VARIABLE"; }
    public String getMedioPago() { return medioPago; }
    public void setMedioPago(String medioPago) { this.medioPago = medioPago; }
    public int getCuotas() { return cuotas; }
    public void setCuotas(int cuotas) { this.cuotas = cuotas; }
}
