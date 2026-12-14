package cl.duoc.hogarsync.dao;

import cl.duoc.hogarsync.conexion.ConexionBD;
import cl.duoc.hogarsync.model.Integrante;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class IntegranteBDDAO implements IntegranteDAO {
    @Override
    public void insertar(Integrante integrante) {
        String sql = "INSERT INTO INTEGRANTE (RUT, NOMBRE_COMPLETO, TELEFONO) VALUES (?, ?, ?)";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, integrante.getRut());
            ps.setString(2, integrante.getNombreCompleto());
            ps.setString(3, integrante.getTelefono());
            ps.executeUpdate();
        } catch (SQLException e) { throw new PersistenciaException("No se pudo registrar el integrante: " + e.getMessage(), e); }
    }

    @Override
    public List<Integrante> obtenerTodos() {
        List<Integrante> lista = new ArrayList<>();
        String sql = "SELECT RUT, NOMBRE_COMPLETO, TELEFONO FROM INTEGRANTE ORDER BY NOMBRE_COMPLETO";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(new Integrante(rs.getString("RUT"), rs.getString("NOMBRE_COMPLETO"), rs.getString("TELEFONO")));
            return lista;
        } catch (SQLException e) { throw new PersistenciaException("No se pudieron consultar integrantes.", e); }
    }

    @Override
    public Integrante buscarPorRut(String rut) {
        String sql = "SELECT RUT, NOMBRE_COMPLETO, TELEFONO FROM INTEGRANTE WHERE RUT = ?";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, rut);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new Integrante(rs.getString(1), rs.getString(2), rs.getString(3));
                return null;
            }
        } catch (SQLException e) { throw new PersistenciaException("No se pudo buscar el integrante.", e); }
    }

    @Override
    public void actualizar(Integrante integrante) {
        String sql = "UPDATE INTEGRANTE SET NOMBRE_COMPLETO = ?, TELEFONO = ? WHERE RUT = ?";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, integrante.getNombreCompleto()); ps.setString(2, integrante.getTelefono());
            ps.setString(3, integrante.getRut()); ps.executeUpdate();
        } catch (SQLException e) { throw new PersistenciaException("No se pudo actualizar el integrante.", e); }
    }

    @Override
    public void eliminar(String rut) {
        String sql = "DELETE FROM INTEGRANTE WHERE RUT = ?";
        try (Connection con = ConexionBD.conectar(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, rut); ps.executeUpdate();
        } catch (SQLException e) { throw new PersistenciaException("No se pudo eliminar. Comprueba que no tenga movimientos asociados.", e); }
    }
}
