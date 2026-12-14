package cl.duoc.hogarsync.controller;

import cl.duoc.hogarsync.dao.IntegranteBDDAO;
import cl.duoc.hogarsync.dao.IntegranteDAO;
import cl.duoc.hogarsync.dao.MovimientoBDDAO;
import cl.duoc.hogarsync.dao.MovimientoDAO;
import cl.duoc.hogarsync.model.EstadoMovimiento;
import cl.duoc.hogarsync.model.GastoFijo;
import cl.duoc.hogarsync.model.GastoVariable;
import cl.duoc.hogarsync.model.Ingreso;
import cl.duoc.hogarsync.model.Integrante;
import cl.duoc.hogarsync.model.Movimiento;
import cl.duoc.hogarsync.service.IntegranteService;
import cl.duoc.hogarsync.service.MovimientoService;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Controlador de la única ventana de HogarSync.
 * Solo se ocupa de la interfaz: lee los campos, llama a los servicios y muestra resultados.
 * Las reglas de negocio están en MovimientoService e IntegranteService.
 */
public class MainController {

    private static final String TIPO_FIJO = "Gasto fijo";
    private static final String TIPO_VARIABLE = "Gasto variable";
    private static final String TIPO_INGRESO = "Ingreso";
    private static final String TEXTO_CODIGO_NUEVO = "Se genera al guardar";

    // ---------- Formulario de movimientos (izquierda) ----------
    @FXML private TextField txtCodigo;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtDescripcion;
    @FXML private DatePicker dpFecha;
    @FXML private TextField txtMonto;
    @FXML private ComboBox<Integrante> cmbIntegrante;
    @FXML private VBox panelFijo;
    @FXML private TextField txtDiaVencimiento;
    @FXML private ComboBox<String> cmbTipoCuenta;
    @FXML private DatePicker dpFechaPago;
    @FXML private VBox panelVariable;
    @FXML private ComboBox<String> cmbMedioPago;
    @FXML private TextField txtCuotas;
    @FXML private VBox panelIngreso;
    @FXML private ComboBox<String> cmbOrigen;
    @FXML private ComboBox<String> cmbPeriodicidad;
    @FXML private Button btnGuardarMovimiento;
    @FXML private Button btnNuevoMovimiento;

    // ---------- Administración de integrantes (izquierda) ----------
    @FXML private TextField txtRut;
    @FXML private TextField txtNombre;
    @FXML private TextField txtTelefono;
    @FXML private Button btnGuardarIntegrante;
    @FXML private Button btnNuevoIntegrante;
    @FXML private Button btnEliminarIntegrante;
    @FXML private TableView<Integrante> tablaIntegrantes;
    @FXML private TableColumn<Integrante, String> colRut;
    @FXML private TableColumn<Integrante, String> colNombre;
    @FXML private TableColumn<Integrante, String> colTelefono;

    // ---------- Movimientos (derecha) ----------
    @FXML private TextField txtBuscar;
    @FXML private TableView<Movimiento> tablaMovimientos;
    @FXML private TableColumn<Movimiento, String> colCodigo;
    @FXML private TableColumn<Movimiento, String> colTipo;
    @FXML private TableColumn<Movimiento, String> colDescripcion;
    @FXML private TableColumn<Movimiento, String> colIntegrante;
    @FXML private TableColumn<Movimiento, String> colEstado;
    @FXML private TableColumn<Movimiento, String> colMonto;
    @FXML private Button btnEliminarMovimiento;
    @FXML private Button btnAvanzarEstado;

    // ---------- Barra de mensajes ----------
    @FXML private Label lblMensaje;

    private final MovimientoService movimientoService;
    private final IntegranteService integranteService;

    /** Movimiento cargado en el formulario para modificarlo (null = se está creando uno nuevo). */
    private Movimiento movimientoEnEdicion;
    /** Integrante cargado en el formulario para modificarlo (null = se está creando uno nuevo). */
    private Integrante integranteEnEdicion;

    private final PauseTransition pausaBusqueda = new PauseTransition(Duration.millis(300));

    /** Constructor que usa FXMLLoader: trabaja con los DAO reales de Oracle. */
    public MainController() {
        this(new MovimientoBDDAO(), new IntegranteBDDAO());
    }

    /** Constructor con DAO recibidos por parámetro (permite probar la pantalla sin Oracle). */
    public MainController(MovimientoDAO movimientoDAO, IntegranteDAO integranteDAO) {
        this.movimientoService = new MovimientoService(movimientoDAO);
        this.integranteService = new IntegranteService(integranteDAO);
    }

    // =====================================================================
    // Inicialización
    // =====================================================================

    @FXML
    public void initialize() {
        cmbTipo.setItems(FXCollections.observableArrayList(TIPO_FIJO, TIPO_VARIABLE, TIPO_INGRESO));
        cmbTipoCuenta.setItems(FXCollections.observableArrayList("Arriendo", "Servicios básicos", "Internet"));
        cmbMedioPago.setItems(FXCollections.observableArrayList("Efectivo", "Débito", "Crédito"));
        cmbOrigen.setItems(FXCollections.observableArrayList("Sueldo", "Honorarios", "Otro"));
        cmbPeriodicidad.setItems(FXCollections.observableArrayList("Mensual", "Esporádico"));

        cmbTipo.valueProperty().addListener((obs, anterior, nuevo) -> mostrarCamposSegunTipo());

        configurarTablaMovimientos();
        configurarTablaIntegrantes();

        pausaBusqueda.setOnFinished(e -> buscar());
        txtBuscar.textProperty().addListener((obs, anterior, nuevo) -> pausaBusqueda.playFromStart());

        limpiarFormularioMovimiento();
        limpiarFormularioIntegrante();

        // La ventana se muestra primero; los datos se cargan después para que un fallo de
        // conexión no impida abrirla.
        Platform.runLater(this::cargarDatosIniciales);
    }

    private void configurarTablaMovimientos() {
        colCodigo.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getCodigo()));
        colTipo.setCellValueFactory(d -> new ReadOnlyStringWrapper(nombreTipo(d.getValue())));
        colDescripcion.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getDescripcion()));
        colIntegrante.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getIntegrante().getNombreCompleto()));
        colEstado.setCellValueFactory(d -> new ReadOnlyStringWrapper(simboloEstado(d.getValue().getEstado())));
        colMonto.setCellValueFactory(d -> new ReadOnlyStringWrapper(formatearMonto(d.getValue().calcularMontoFinal())));

        // Al seleccionar un movimiento, sus datos pasan al formulario de la izquierda.
        tablaMovimientos.getSelectionModel().selectedItemProperty().addListener((obs, anterior, seleccionado) -> {
            if (seleccionado != null) {
                cargarMovimientoEnFormulario(seleccionado);
            }
            actualizarBotonesMovimiento();
        });
    }

    private void configurarTablaIntegrantes() {
        colRut.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getRut()));
        colNombre.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getNombreCompleto()));
        colTelefono.setCellValueFactory(d -> new ReadOnlyStringWrapper(d.getValue().getTelefono()));

        tablaIntegrantes.getSelectionModel().selectedItemProperty().addListener((obs, anterior, seleccionado) -> {
            if (seleccionado != null) {
                integranteEnEdicion = seleccionado;
                txtRut.setText(seleccionado.getRut());
                txtNombre.setText(seleccionado.getNombreCompleto());
                txtTelefono.setText(seleccionado.getTelefono());
                txtRut.setDisable(true); // el RUT identifica al integrante y no se modifica
            }
            btnEliminarIntegrante.setDisable(seleccionado == null && integranteEnEdicion == null);
        });
    }

    private void cargarDatosIniciales() {
        try {
            cargarIntegrantes();
            cargarMovimientos(null);
            mensaje("Listo.");
        } catch (RuntimeException e) {
            manejarError(e);
        }
    }

    // =====================================================================
    // Movimientos
    // =====================================================================

    @FXML
    private void onGuardarMovimiento() {
        try {
            Movimiento datos = construirMovimientoDesdeFormulario();
            if (movimientoEnEdicion == null) {
                movimientoService.registrar(datos);
                String codigo = datos.getCodigo();
                limpiarFormularioMovimiento();
                cargarMovimientos(null);
                mensaje("Movimiento " + codigo + " registrado correctamente.");
            } else {
                String codigo = movimientoEnEdicion.getCodigo();
                movimientoService.modificar(movimientoEnEdicion, datos);
                limpiarFormularioMovimiento();
                cargarMovimientos(null);
                mensaje("Movimiento " + codigo + " actualizado correctamente.");
            }
        } catch (RuntimeException e) {
            manejarError(e);
        }
    }

    @FXML
    private void onNuevoMovimiento() {
        limpiarFormularioMovimiento();
        mensaje("Formulario listo para un movimiento nuevo.");
    }

    @FXML
    private void onEliminarMovimiento() {
        Movimiento seleccionado = tablaMovimientos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mensaje("Selecciona un movimiento de la tabla.");
            return;
        }
        if (!movimientoService.esEditable(seleccionado)) {
            advertencia("Un movimiento Cerrado no se puede eliminar.");
            return;
        }
        if (!confirmar("Confirmar eliminación", "¿Eliminar el movimiento " + seleccionado.getCodigo() + "?")) {
            return;
        }
        try {
            movimientoService.eliminar(seleccionado);
            if (movimientoEnEdicion != null && seleccionado.getCodigo().equals(movimientoEnEdicion.getCodigo())) {
                limpiarFormularioMovimiento();
            }
            cargarMovimientos(null);
            mensaje("Movimiento " + seleccionado.getCodigo() + " eliminado.");
        } catch (RuntimeException e) {
            manejarError(e);
        }
    }

    @FXML
    private void onAvanzarEstado() {
        Movimiento seleccionado = tablaMovimientos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mensaje("Selecciona un movimiento de la tabla.");
            return;
        }
        try {
            String nuevoEstado = movimientoService.avanzarEstado(seleccionado);
            cargarMovimientos(seleccionado.getCodigo());
            mensaje("Movimiento " + seleccionado.getCodigo() + " avanzó a " + nuevoEstado + ".");
        } catch (RuntimeException e) {
            tablaMovimientos.refresh();
            manejarError(e);
        }
    }

    private Movimiento construirMovimientoDesdeFormulario() {
        String tipo = cmbTipo.getValue();
        if (tipo == null) {
            throw new IllegalArgumentException("Selecciona el tipo de movimiento.");
        }
        String descripcion = txtDescripcion.getText() == null ? "" : txtDescripcion.getText().trim();
        LocalDate fecha = dpFecha.getValue();
        BigDecimal monto = parsearMonto(txtMonto.getText());
        Integrante integrante = cmbIntegrante.getValue();
        String estado = movimientoEnEdicion == null ? EstadoMovimiento.PENDIENTE : movimientoEnEdicion.getEstado();

        if (TIPO_FIJO.equals(tipo)) {
            int dia = parsearEntero(txtDiaVencimiento.getText(), "día de vencimiento");
            return new GastoFijo(null, descripcion, fecha, monto, estado, integrante, dia,
                    cmbTipoCuenta.getValue(), dpFechaPago.getValue());
        }
        if (TIPO_VARIABLE.equals(tipo)) {
            int cuotas = parsearEntero(txtCuotas.getText(), "número de cuotas");
            return new GastoVariable(null, descripcion, fecha, monto, estado, integrante,
                    cmbMedioPago.getValue(), cuotas);
        }
        return new Ingreso(null, descripcion, fecha, monto, estado, integrante,
                cmbOrigen.getValue(), cmbPeriodicidad.getValue());
    }

    private void cargarMovimientoEnFormulario(Movimiento m) {
        movimientoEnEdicion = m;
        limpiarCamposEspecificos();

        txtCodigo.setText(m.getCodigo());
        txtDescripcion.setText(m.getDescripcion());
        dpFecha.setValue(m.getFecha());
        txtMonto.setText(m.getMontoBase().stripTrailingZeros().toPlainString());
        seleccionarIntegrante(m.getIntegrante().getRut());

        if (m instanceof GastoFijo fijo) {
            cmbTipo.setValue(TIPO_FIJO);
            txtDiaVencimiento.setText(String.valueOf(fijo.getDiaVencimiento()));
            cmbTipoCuenta.setValue(fijo.getTipoCuenta());
            dpFechaPago.setValue(fijo.getFechaPago());
        } else if (m instanceof GastoVariable variable) {
            cmbTipo.setValue(TIPO_VARIABLE);
            cmbMedioPago.setValue(variable.getMedioPago());
            txtCuotas.setText(String.valueOf(variable.getCuotas()));
        } else if (m instanceof Ingreso ingreso) {
            cmbTipo.setValue(TIPO_INGRESO);
            cmbOrigen.setValue(ingreso.getOrigen());
            cmbPeriodicidad.setValue(ingreso.getPeriodicidad());
        }

        cmbTipo.setDisable(true); // el tipo de un movimiento existente no cambia
        mostrarCamposSegunTipo();
        actualizarFechaPagoHabilitada();
        actualizarBotonesMovimiento();

        if (!movimientoService.esEditable(m)) {
            mensaje("El movimiento " + m.getCodigo() + " está Cerrado: solo se puede consultar.");
        }
    }

    private void limpiarFormularioMovimiento() {
        movimientoEnEdicion = null;
        txtCodigo.setText(TEXTO_CODIGO_NUEVO);
        cmbTipo.setDisable(false);
        cmbTipo.getSelectionModel().selectFirst();
        txtDescripcion.clear();
        dpFecha.setValue(LocalDate.now());
        txtMonto.clear();
        cmbIntegrante.setValue(null);
        limpiarCamposEspecificos();
        mostrarCamposSegunTipo();
        actualizarFechaPagoHabilitada();
        tablaMovimientos.getSelectionModel().clearSelection();
        actualizarBotonesMovimiento();
    }

    private void limpiarCamposEspecificos() {
        txtDiaVencimiento.clear();
        cmbTipoCuenta.setValue(null);
        dpFechaPago.setValue(null);
        cmbMedioPago.setValue(null);
        txtCuotas.clear();
        cmbOrigen.setValue(null);
        cmbPeriodicidad.setValue(null);
    }

    /** Muestra solo los campos del tipo elegido (gasto fijo, gasto variable o ingreso). */
    private void mostrarCamposSegunTipo() {
        String tipo = cmbTipo.getValue();
        mostrar(panelFijo, TIPO_FIJO.equals(tipo));
        mostrar(panelVariable, TIPO_VARIABLE.equals(tipo));
        mostrar(panelIngreso, TIPO_INGRESO.equals(tipo));
    }

    private void mostrar(VBox panel, boolean visible) {
        panel.setVisible(visible);
        panel.setManaged(visible);
    }

    /** La fecha de pago de un gasto fijo solo se puede indicar cuando ya no está Pendiente. */
    private void actualizarFechaPagoHabilitada() {
        boolean pendiente = movimientoEnEdicion == null
                || EstadoMovimiento.PENDIENTE.equals(movimientoEnEdicion.getEstado());
        dpFechaPago.setDisable(pendiente);
        if (pendiente) {
            dpFechaPago.setValue(null);
        }
    }

    private void actualizarBotonesMovimiento() {
        Movimiento seleccionado = tablaMovimientos.getSelectionModel().getSelectedItem();
        btnEliminarMovimiento.setDisable(!movimientoService.esEditable(seleccionado));
        btnAvanzarEstado.setDisable(!movimientoService.esEditable(seleccionado));
        btnGuardarMovimiento.setDisable(movimientoEnEdicion != null && !movimientoService.esEditable(movimientoEnEdicion));
    }

    private void seleccionarIntegrante(String rut) {
        cmbIntegrante.setValue(null);
        for (Integrante integrante : cmbIntegrante.getItems()) {
            if (integrante.getRut().equals(rut)) {
                cmbIntegrante.setValue(integrante);
                return;
            }
        }
    }

    /** Recarga la tabla (respetando la búsqueda) y, si se indica, vuelve a seleccionar ese código. */
    private void cargarMovimientos(String codigoASeleccionar) {
        List<Movimiento> lista = movimientoService.listar(txtBuscar.getText());
        tablaMovimientos.setItems(FXCollections.observableArrayList(lista));
        if (codigoASeleccionar != null) {
            for (Movimiento m : tablaMovimientos.getItems()) {
                if (codigoASeleccionar.equals(m.getCodigo())) {
                    tablaMovimientos.getSelectionModel().select(m);
                    break;
                }
            }
        }
        actualizarBotonesMovimiento();
    }

    private void buscar() {
        try {
            cargarMovimientos(null);
            String texto = txtBuscar.getText();
            if (texto != null && !texto.isBlank()) {
                mensaje("Búsqueda: " + tablaMovimientos.getItems().size() + " movimiento(s) encontrado(s).");
            } else {
                mensaje("Listo.");
            }
        } catch (RuntimeException e) {
            mensaje("Error en la búsqueda: " + textoDeError(e));
        }
    }

    // =====================================================================
    // Integrantes
    // =====================================================================

    @FXML
    private void onGuardarIntegrante() {
        try {
            boolean esNuevo = integranteEnEdicion == null;
            String rut = esNuevo ? txtRut.getText() : integranteEnEdicion.getRut();
            Integrante guardado = integranteService.guardar(rut, txtNombre.getText(), txtTelefono.getText(), esNuevo);
            limpiarFormularioIntegrante();
            cargarIntegrantes();
            cargarMovimientos(null); // por si cambió el nombre de un integrante con movimientos
            mensaje("Integrante " + guardado.getNombreCompleto() + (esNuevo ? " registrado." : " actualizado."));
        } catch (RuntimeException e) {
            manejarError(e);
        }
    }

    @FXML
    private void onNuevoIntegrante() {
        limpiarFormularioIntegrante();
        mensaje("Formulario listo para un integrante nuevo.");
    }

    @FXML
    private void onEliminarIntegrante() {
        Integrante seleccionado = integranteEnEdicion != null
                ? integranteEnEdicion : tablaIntegrantes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mensaje("Selecciona un integrante de la tabla.");
            return;
        }
        if (!confirmar("Confirmar eliminación", "¿Eliminar al integrante " + seleccionado.getNombreCompleto() + "?")) {
            return;
        }
        try {
            integranteService.eliminar(seleccionado.getRut());
            limpiarFormularioIntegrante();
            cargarIntegrantes();
            mensaje("Integrante " + seleccionado.getNombreCompleto() + " eliminado.");
        } catch (RuntimeException e) {
            manejarError(e);
        }
    }

    private void cargarIntegrantes() {
        Integrante elegido = cmbIntegrante.getValue();
        List<Integrante> lista = integranteService.listar();
        cmbIntegrante.setItems(FXCollections.observableArrayList(lista));
        tablaIntegrantes.setItems(FXCollections.observableArrayList(lista));
        if (elegido != null) {
            seleccionarIntegrante(elegido.getRut());
        }
    }

    private void limpiarFormularioIntegrante() {
        integranteEnEdicion = null;
        txtRut.clear();
        txtNombre.clear();
        txtTelefono.clear();
        txtRut.setDisable(false);
        tablaIntegrantes.getSelectionModel().clearSelection();
        btnEliminarIntegrante.setDisable(true);
    }

    // =====================================================================
    // Conversión de datos y mensajes
    // =====================================================================

    /** Acepta 150000, 150.000, 150000,50 o $150.000 (el punto de miles es costumbre chilena). */
    private BigDecimal parsearMonto(String texto) {
        String t = texto == null ? "" : texto.trim().replace("$", "").replace(" ", "");
        if (t.isEmpty()) {
            throw new IllegalArgumentException("Ingresa el monto.");
        }
        if (t.contains(".") && t.contains(",")) {
            t = t.replace(".", "").replace(",", ".");
        } else if (t.matches("\\d{1,3}(\\.\\d{3})+")) {
            t = t.replace(".", "");
        } else {
            t = t.replace(",", ".");
        }
        try {
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El monto debe ser un número válido.");
        }
    }

    private int parsearEntero(String texto, String nombreCampo) {
        String t = texto == null ? "" : texto.trim();
        if (t.isEmpty()) {
            throw new IllegalArgumentException("Ingresa el " + nombreCampo + ".");
        }
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El " + nombreCampo + " debe ser un número entero.");
        }
    }

    private String nombreTipo(Movimiento m) {
        if (m instanceof GastoFijo) return TIPO_FIJO;
        if (m instanceof GastoVariable) return TIPO_VARIABLE;
        return TIPO_INGRESO;
    }

    private String simboloEstado(String estado) {
        if (EstadoMovimiento.PENDIENTE.equals(estado)) return "○ Pendiente";
        if (EstadoMovimiento.PAGADO.equals(estado)) return "● Pagado";
        if (EstadoMovimiento.CONCILIADO.equals(estado)) return "✓ Conciliado";
        return "■ Cerrado";
    }

    private String formatearMonto(BigDecimal valor) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-CL")).format(valor);
    }

    private void mensaje(String texto) {
        lblMensaje.setText(texto);
    }

    /** Errores de validación se muestran como advertencia; los de base de datos, como error. */
    private void manejarError(RuntimeException e) {
        String texto = textoDeError(e);
        if (e instanceof IllegalArgumentException || e instanceof IllegalStateException) {
            advertencia(texto);
        } else {
            error(texto);
        }
    }

    /** Texto del error; si hay una causa (por ejemplo el error de Oracle), se agrega para poder diagnosticar. */
    private String textoDeError(RuntimeException e) {
        String texto = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        Throwable causa = e.getCause();
        if (causa != null && causa.getMessage() != null && !texto.contains(causa.getMessage())) {
            texto += "\n\nDetalle técnico: " + causa.getMessage();
        }
        return texto;
    }

    private void advertencia(String texto) {
        mensaje(texto);
        Alert alerta = new Alert(Alert.AlertType.WARNING, texto, ButtonType.OK);
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    private void error(String texto) {
        mensaje("Error: " + texto);
        Alert alerta = new Alert(Alert.AlertType.ERROR, texto, ButtonType.OK);
        alerta.setHeaderText("No se pudo completar la operación");
        alerta.showAndWait();
    }

    private boolean confirmar(String titulo, String texto) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, texto, ButtonType.YES, ButtonType.NO);
        alerta.setHeaderText(titulo);
        return alerta.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }
}
