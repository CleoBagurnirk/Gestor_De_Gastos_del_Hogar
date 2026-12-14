
package cl.duoc.hogarsync.conexion;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionBD {

    private ConexionBD() { }

    public static Connection conectar() throws SQLException {

        // Datos de conexión Oracle
        String walletDir = "C:/Users/a/Desktop/Duoc/HogarSync/database";
        String alias = "basededatospoo123_low";
        String usuario = "ADMIN";
        String clave = "Demonday#261";

        System.setProperty("oracle.net.tns_admin", walletDir);

        String url = "jdbc:oracle:thin:@" + alias;

        return DriverManager.getConnection(url, usuario, clave);
    }
}
