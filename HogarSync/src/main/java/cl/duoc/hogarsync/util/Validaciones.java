package cl.duoc.hogarsync.util;

public class Validaciones {
    private Validaciones() { }

    public static boolean validarTelefono(String telefono) {
        return telefono != null && telefono.matches("[0-9]{9}");
    }

    public static boolean validarRut(String rut) {
        if (rut == null) return false;
        String limpio = rut.replace(".", "").replace("-", "").toUpperCase().trim();
        if (!limpio.matches("[0-9]{7,8}[0-9K]")) return false;
        String cuerpo = limpio.substring(0, limpio.length() - 1);
        char dv = limpio.charAt(limpio.length() - 1);
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resto = 11 - (suma % 11);
        char esperado = resto == 11 ? '0' : resto == 10 ? 'K' : (char) ('0' + resto);
        return dv == esperado;
    }
}
