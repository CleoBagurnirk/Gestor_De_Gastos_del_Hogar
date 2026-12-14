package cl.duoc.hogarsync.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

public class GastoFijo extends Movimiento implements Reportable {
    private int diaVencimiento;
    private String tipoCuenta;
    private LocalDate fechaPago;

    public GastoFijo(String codigo, String descripcion, LocalDate fecha, BigDecimal montoBase,
                     String estado, Integrante integrante, int diaVencimiento,
                     String tipoCuenta, LocalDate fechaPago) {
        super(codigo, descripcion, fecha, montoBase, estado, integrante);
        this.diaVencimiento = diaVencimiento;
        this.tipoCuenta = tipoCuenta;
        this.fechaPago = fechaPago;
    }

    @Override
    public BigDecimal calcularMontoFinal() {
        LocalDate vencimiento = getFecha().withDayOfMonth(Math.min(diaVencimiento, getFecha().lengthOfMonth()));
        if (fechaPago != null && fechaPago.isAfter(vencimiento)) {
            return getMontoBase().multiply(new BigDecimal("1.05")).setScale(0, RoundingMode.HALF_UP);
        }
        return getMontoBase().setScale(0, RoundingMode.HALF_UP);
    }

    @Override
    public String generarResumen() {
        return "Gasto fijo " + tipoCuenta + ", vence el día " + diaVencimiento
                + (fechaPago == null ? ", pendiente de pago." : ", pagado el " + fechaPago + ".");
    }

    @Override
    public String getTipo() { return "GASTO_FIJO"; }
    public int getDiaVencimiento() { return diaVencimiento; }
    public void setDiaVencimiento(int diaVencimiento) { this.diaVencimiento = diaVencimiento; }
    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String tipoCuenta) { this.tipoCuenta = tipoCuenta; }
    public LocalDate getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDate fechaPago) { this.fechaPago = fechaPago; }
}
