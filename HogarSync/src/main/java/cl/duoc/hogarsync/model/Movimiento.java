package cl.duoc.hogarsync.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public abstract class Movimiento {
    private String codigo;
    private String descripcion;
    private LocalDate fecha;
    private BigDecimal montoBase;
    private String estado;
    private Integrante integrante;

    protected Movimiento(String codigo, String descripcion, LocalDate fecha, BigDecimal montoBase,
                         String estado, Integrante integrante) {
        this.codigo = codigo;
        this.descripcion = descripcion;
        this.fecha = fecha;
        this.montoBase = montoBase;
        this.estado = estado;
        this.integrante = integrante;
    }

    public abstract BigDecimal calcularMontoFinal();

    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public BigDecimal getMontoBase() { return montoBase; }
    public void setMontoBase(BigDecimal montoBase) { this.montoBase = montoBase; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public Integrante getIntegrante() { return integrante; }
    public void setIntegrante(Integrante integrante) { this.integrante = integrante; }
    public abstract String getTipo();
}
