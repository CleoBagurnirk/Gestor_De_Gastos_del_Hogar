package cl.duoc.hogarsync.dao;

import cl.duoc.hogarsync.conexion.ConexionBD;
import cl.duoc.hogarsync.model.*;
import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class MovimientoBDDAO implements MovimientoDAO {

    @Override
    public void insertar(Movimiento movimiento) {
        String codigo = generarCodigo(movimiento.getTipo());
        String sql = "INSERT INTO MOVIMIENTO (CODIGO,TIPO,DESCRIPCION,FECHA,MONTO_BASE,ESTADO,RUT_INTEGRANTE," +
                "DIA_VENCIMIENTO,TIPO_CUENTA,FECHA_PAGO,MEDIO_PAGO,CUOTAS,ORIGEN,PERIODICIDAD) " +
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        if (existeCodigo(codigo)) {
            throw new PersistenciaException("El código generado ya existe. Intenta nuevamente.");
        }
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            movimiento.setCodigo(codigo);
            completarParametros(ps, movimiento, true);
            ps.executeUpdate();
        } catch (SQLException e) { throw new PersistenciaException("No se pudo registrar el movimiento: " + e.getMessage(), e); }
    }

    private String generarCodigo(String tipo) {
        String secuencia;
        String prefijo;
        String formato;
        if ("GASTO_FIJO".equals(tipo)) { secuencia = "SEQ_GASTO_FIJO"; prefijo = "GF"; formato = "%04d"; }
        else if ("GASTO_VARIABLE".equals(tipo)) { secuencia = "SEQ_GASTO_VARIABLE"; prefijo = "GV"; formato = "%04d"; }
        else { secuencia = "SEQ_INGRESO"; prefijo = "ING"; formato = "%03d"; }
        String sql = "SELECT " + secuencia + ".NEXTVAL FROM DUAL";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return prefijo + String.format(formato, rs.getLong(1));
        } catch (SQLException e) { throw new PersistenciaException("No se pudo generar el código.", e); }
    }

    private void completarParametros(PreparedStatement ps, Movimiento m, boolean incluirCodigo) throws SQLException {
        int i = 1;
        if (incluirCodigo) ps.setString(i++, m.getCodigo());
        ps.setString(i++, m.getTipo());
        ps.setString(i++, m.getDescripcion());
        ps.setDate(i++, Date.valueOf(m.getFecha()));
        ps.setBigDecimal(i++, m.getMontoBase());
        ps.setString(i++, m.getEstado());
        ps.setString(i++, m.getIntegrante().getRut());

        if (m instanceof GastoFijo gf) {
            ps.setInt(i++, gf.getDiaVencimiento()); ps.setString(i++, gf.getTipoCuenta());
            if (gf.getFechaPago() == null) ps.setNull(i++, Types.DATE); else ps.setDate(i++, Date.valueOf(gf.getFechaPago()));
            ps.setNull(i++, Types.VARCHAR); ps.setNull(i++, Types.NUMERIC);
            ps.setNull(i++, Types.VARCHAR); ps.setNull(i, Types.VARCHAR);
        } else if (m instanceof GastoVariable gv) {
            ps.setNull(i++, Types.NUMERIC); ps.setNull(i++, Types.VARCHAR); ps.setNull(i++, Types.DATE);
            ps.setString(i++, gv.getMedioPago()); ps.setInt(i++, gv.getCuotas());
            ps.setNull(i++, Types.VARCHAR); ps.setNull(i, Types.VARCHAR);
        } else if (m instanceof Ingreso ingreso) {
            ps.setNull(i++, Types.NUMERIC); ps.setNull(i++, Types.VARCHAR); ps.setNull(i++, Types.DATE);
            ps.setNull(i++, Types.VARCHAR); ps.setNull(i++, Types.NUMERIC);
            ps.setString(i++, ingreso.getOrigen()); ps.setString(i, ingreso.getPeriodicidad());
        }
    }

    @Override
    public List<Movimiento> obtenerTodos() {
        return ejecutarConsulta("SELECT * FROM MOVIMIENTO ORDER BY FECHA DESC, CODIGO");
    }

    @Override
    public List<Movimiento> buscar(String texto) {
        String sql = "SELECT M.* FROM MOVIMIENTO M JOIN INTEGRANTE I ON I.RUT=M.RUT_INTEGRANTE " +
                "WHERE UPPER(M.CODIGO) LIKE ? OR UPPER(I.RUT) LIKE ? OR UPPER(I.NOMBRE_COMPLETO) LIKE ? " +
                "ORDER BY M.FECHA DESC";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            String valor = "%" + texto.toUpperCase() + "%";
            ps.setString(1, valor); ps.setString(2, valor); ps.setString(3, valor);
            try (ResultSet rs = ps.executeQuery()) { return mapear(rs); }
        } catch (SQLException e) { throw new PersistenciaException("No se pudo realizar la búsqueda.", e); }
    }

    private List<Movimiento> ejecutarConsulta(String sql) {
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) { return mapear(rs); }
        catch (SQLException e) { throw new PersistenciaException("No se pudieron consultar movimientos.", e); }
    }

    private List<Movimiento> mapear(ResultSet rs) throws SQLException {
        List<Movimiento> lista = new ArrayList<>();
        while (rs.next()) {
            String rut = rs.getString("RUT_INTEGRANTE");
            Integrante integrante = new IntegranteBDDAO().buscarPorRut(rut);
            String tipo = rs.getString("TIPO");
            String codigo = rs.getString("CODIGO");
            String descripcion = rs.getString("DESCRIPCION");
            LocalDate fecha = rs.getDate("FECHA").toLocalDate();
            BigDecimal monto = rs.getBigDecimal("MONTO_BASE");
            String estado = rs.getString("ESTADO");
            Movimiento movimiento;
            if ("GASTO_FIJO".equals(tipo)) {
                Date pago = rs.getDate("FECHA_PAGO");
                movimiento = new GastoFijo(codigo, descripcion, fecha, monto, estado, integrante,
                        rs.getInt("DIA_VENCIMIENTO"), rs.getString("TIPO_CUENTA"), pago == null ? null : pago.toLocalDate());
            } else if ("GASTO_VARIABLE".equals(tipo)) {
                movimiento = new GastoVariable(codigo, descripcion, fecha, monto, estado, integrante,
                        rs.getString("MEDIO_PAGO"), rs.getInt("CUOTAS"));
            } else {
                movimiento = new Ingreso(codigo, descripcion, fecha, monto, estado, integrante,
                        rs.getString("ORIGEN"), rs.getString("PERIODICIDAD"));
            }
            lista.add(movimiento);
        }
        return lista;
    }

    @Override
    public void actualizar(Movimiento movimiento) {
        String estadoActual = obtenerEstadoActual(movimiento.getCodigo());
        if (EstadoMovimiento.CERRADO.equals(estadoActual)) {
            throw new PersistenciaException("Un movimiento Cerrado no se puede modificar.");
        }
        if (!movimiento.getEstado().equals(estadoActual)
                && !EstadoMovimiento.siguiente(estadoActual).equals(movimiento.getEstado())) {
            throw new PersistenciaException("El estado solo puede avanzar al siguiente estado.");
        }
        String sql = "UPDATE MOVIMIENTO SET TIPO=?,DESCRIPCION=?,FECHA=?,MONTO_BASE=?,ESTADO=?,RUT_INTEGRANTE=?," +
                "DIA_VENCIMIENTO=?,TIPO_CUENTA=?,FECHA_PAGO=?,MEDIO_PAGO=?,CUOTAS=?,ORIGEN=?,PERIODICIDAD=? WHERE CODIGO=?";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            completarParametros(ps, movimiento, false);
            ps.setString(14, movimiento.getCodigo());
            ps.executeUpdate();
        } catch (SQLException e) { throw new PersistenciaException("No se pudo actualizar el movimiento.", e); }
    }

    @Override
    public void eliminar(String codigo) {
        if (EstadoMovimiento.CERRADO.equals(obtenerEstadoActual(codigo))) {
            throw new PersistenciaException("Un movimiento Cerrado no se puede eliminar.");
        }
        String sql = "DELETE FROM MOVIMIENTO WHERE CODIGO=?";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigo); ps.executeUpdate();
        } catch (SQLException e) { throw new PersistenciaException("No se pudo eliminar el movimiento.", e); }
    }

    private String obtenerEstadoActual(String codigo) {
        String sql = "SELECT ESTADO FROM MOVIMIENTO WHERE CODIGO=?";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new PersistenciaException("No existe el movimiento " + codigo + ".");
                return rs.getString(1);
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo validar el estado del movimiento.", e);
        }
    }

    @Override
    public boolean existeCodigo(String codigo) {
        String sql = "SELECT COUNT(*) FROM MOVIMIENTO WHERE CODIGO=?";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigo);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1) > 0; }
        } catch (SQLException e) { throw new PersistenciaException("No se pudo validar el código.", e); }
    }

    @Override
    public int contarPorIntegrante(String rut) {
        return contar("SELECT COUNT(*) FROM MOVIMIENTO WHERE RUT_INTEGRANTE=?", rut);
    }

    @Override
    public int contarAbiertosPorTipo(String tipo) {
        String sql = "SELECT COUNT(*) FROM MOVIMIENTO WHERE TIPO=? AND ESTADO <> 'Cerrado'";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, tipo);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        } catch (SQLException e) { throw new PersistenciaException("No se pudo comprobar la capacidad por tipo.", e); }
    }

    private int contar(String sql, String valor) {
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, valor);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        } catch (SQLException e) { throw new PersistenciaException("No se pudo comprobar el límite de movimientos.", e); }
    }
}
