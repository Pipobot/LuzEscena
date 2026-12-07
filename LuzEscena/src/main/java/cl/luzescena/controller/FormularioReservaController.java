package cl.luzescena.controller;

import cl.luzescena.exception.PersistenciaException;
import cl.luzescena.exception.ValidacionException;
import cl.luzescena.model.EstadoSolicitud;
import cl.luzescena.model.FocoLED;
import cl.luzescena.model.MontajeFoco;
import cl.luzescena.model.Organizador;
import cl.luzescena.model.Proyector;
import cl.luzescena.model.ReservaIluminacion;
import cl.luzescena.model.ResolucionProyector;
import cl.luzescena.model.SoporteProyector;
import cl.luzescena.model.TipoSolicitud;
import cl.luzescena.repository.LuzEscenaRepository;
import cl.luzescena.util.Alertas;
import cl.luzescena.util.Validador;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.util.List;

/**
 * Controlador del formulario secundario, usado para registrar (RF1) y editar (RF4) solicitudes.
 * Se abre en una ventana modal y recibe el Repository y la solicitud a editar desde PrincipalController.
 */
public class FormularioReservaController {

    @FXML private Label lblTitulo;
    @FXML private TextField txtCodigo;
    @FXML private ComboBox<TipoSolicitud> cmbTipo;
    @FXML private TextField txtDescripcion;
    @FXML private TextField txtJornadas;
    @FXML private ComboBox<EstadoSolicitud> cmbEstado;

    @FXML private RadioButton rbExistente;
    @FXML private RadioButton rbNuevo;
    @FXML private ComboBox<Organizador> cmbOrganizador;
    @FXML private GridPane panelOrganizadorNuevo;
    @FXML private TextField txtOrgCodigo;
    @FXML private TextField txtOrgNombre;
    @FXML private TextField txtOrgCorreo;

    @FXML private VBox panelFoco;
    @FXML private TextField txtPotencia;
    @FXML private ComboBox<MontajeFoco> cmbMontaje;

    @FXML private VBox panelProyector;
    @FXML private ComboBox<ResolucionProyector> cmbResolucion;
    @FXML private ComboBox<SoporteProyector> cmbSoporte;

    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;

    private LuzEscenaRepository repository;
    private ReservaIluminacion reservaEditada;   // null cuando se registra una solicitud nueva
    private boolean guardado;

    @FXML
    private void initialize() {
        ToggleGroup grupoOrganizador = new ToggleGroup();
        rbExistente.setToggleGroup(grupoOrganizador);
        rbNuevo.setToggleGroup(grupoOrganizador);
        rbExistente.setSelected(true);
        rbExistente.selectedProperty().addListener((observable, anterior, actual) -> actualizarModoOrganizador());

        cmbTipo.setItems(FXCollections.observableArrayList(TipoSolicitud.values()));
        cmbTipo.valueProperty().addListener((observable, anterior, actual) -> actualizarCamposPorTipo(actual));
        cmbMontaje.setItems(FXCollections.observableArrayList(MontajeFoco.values()));
        cmbResolucion.setItems(FXCollections.observableArrayList(ResolucionProyector.values()));
        cmbSoporte.setItems(FXCollections.observableArrayList(SoporteProyector.values()));

        // Toda solicitud nueva inicia en Pendiente; al editar se habilitan las opciones permitidas por R1.
        cmbEstado.setItems(FXCollections.observableArrayList(EstadoSolicitud.PENDIENTE));
        cmbEstado.setValue(EstadoSolicitud.PENDIENTE);
        cmbEstado.setDisable(true);

        actualizarCamposPorTipo(null);
        actualizarModoOrganizador();
    }

    /**
     * Recibe los datos desde la vista principal.
     *
     * @param repository único punto de acceso a los datos
     * @param reserva    solicitud a editar, o null para registrar una nueva
     */
    public void configurar(LuzEscenaRepository repository, ReservaIluminacion reserva) {
        this.repository = repository;
        this.reservaEditada = reserva;
        try {
            List<Organizador> organizadores = repository.listarOrganizadores();
            cmbOrganizador.setItems(FXCollections.observableArrayList(organizadores));
            txtOrgCodigo.setText(repository.sugerirCodigoOrganizador());
            if (organizadores.isEmpty()) {
                rbNuevo.setSelected(true);
                rbExistente.setDisable(true);
            }
            if (reserva == null) {
                txtCodigo.setText(repository.sugerirCodigoReserva());
            }
        } catch (PersistenciaException e) {
            Alertas.error("Error de base de datos", e.getMessage());
        }

        if (reserva != null) {
            precargar(reserva);
        }
    }

    public boolean isGuardado() {
        return guardado;
    }

    // ------------------------------------------------------------------ comportamiento de la vista

    /** RF6: solo se habilitan los campos propios del tipo elegido. */
    private void actualizarCamposPorTipo(TipoSolicitud tipo) {
        panelFoco.setDisable(tipo != TipoSolicitud.FOCO_LED);
        panelProyector.setDisable(tipo != TipoSolicitud.PROYECTOR);
    }

    private void actualizarModoOrganizador() {
        boolean usarExistente = rbExistente.isSelected();
        cmbOrganizador.setDisable(!usarExistente);
        panelOrganizadorNuevo.setDisable(usarExistente);
    }

    /** RF4: carga el formulario con los datos de la solicitud y bloquea el código. */
    private void precargar(ReservaIluminacion reserva) {
        lblTitulo.setText("Editar solicitud " + reserva.getCodigo());
        txtCodigo.setText(reserva.getCodigo());
        txtCodigo.setDisable(true);
        txtDescripcion.setText(reserva.getDescripcion());
        txtJornadas.setText(String.valueOf(reserva.getCantidadJornadas()));

        // R1: solo se puede mantener el estado actual o pasar al siguiente.
        EstadoSolicitud actual = reserva.getEstado();
        cmbEstado.setItems(FXCollections.observableArrayList(actual, actual.siguiente()));
        cmbEstado.setValue(actual);
        cmbEstado.setDisable(false);

        cmbOrganizador.setValue(reserva.getOrganizador());
        cmbTipo.setValue(reserva.getTipo());

        if (reserva instanceof FocoLED foco) {
            txtPotencia.setText(String.valueOf(foco.getPotenciaWatts()));
            cmbMontaje.setValue(foco.getMontaje());
        } else if (reserva instanceof Proyector proyector) {
            cmbResolucion.setValue(proyector.getResolucion());
            cmbSoporte.setValue(proyector.getSoporte());
        }
    }

    // ------------------------------------------------------------------ acciones

    @FXML
    private void onGuardar() {
        try {
            ReservaIluminacion solicitud = construirSolicitud();
            boolean organizadorNuevo = rbNuevo.isSelected();

            if (reservaEditada == null) {
                repository.registrar(solicitud, organizadorNuevo);
            } else {
                repository.actualizar(solicitud, organizadorNuevo);
            }
            // Solo se llega aquí si la base de datos confirmó la operación.
            guardado = true;
            cerrar();
        } catch (ValidacionException e) {
            Alertas.advertencia("Datos inválidos", e.getMessage());
        } catch (PersistenciaException e) {
            Alertas.error("Error de base de datos", e.getMessage() + "\n\nLa solicitud NO fue guardada.");
        }
    }

    @FXML
    private void onCancelar() {
        guardado = false;
        cerrar();
    }

    /** Lee y valida los campos habilitados. Los campos deshabilitados no se procesan. */
    private ReservaIluminacion construirSolicitud() throws ValidacionException {
        Organizador organizador = leerOrganizador();
        TipoSolicitud tipo = Validador.objetoObligatorio(cmbTipo.getValue(), "Debe seleccionar el tipo de solicitud (FocoLED o Proyector).");
        String codigo = reservaEditada == null ? txtCodigo.getText() : reservaEditada.getCodigo();
        String descripcion = txtDescripcion.getText();
        int jornadas = Validador.entero(txtJornadas.getText(), "La cantidad de jornadas");
        EstadoSolicitud estado = Validador.objetoObligatorio(cmbEstado.getValue(), "Debe seleccionar el estado de la solicitud.");

        return switch (tipo) {
            case FOCO_LED -> new FocoLED(codigo, descripcion, jornadas, estado, organizador,
                    Validador.entero(txtPotencia.getText(), "La potencia en watts"), cmbMontaje.getValue());
            case PROYECTOR -> new Proyector(codigo, descripcion, jornadas, estado, organizador,
                    cmbResolucion.getValue(), cmbSoporte.getValue());
        };
    }

    private Organizador leerOrganizador() throws ValidacionException {
        if (rbNuevo.isSelected()) {
            return new Organizador(txtOrgCodigo.getText(), txtOrgNombre.getText(), txtOrgCorreo.getText());
        }
        return Validador.objetoObligatorio(cmbOrganizador.getValue(),
                "Debe seleccionar un organizador existente o registrar uno nuevo.");
    }

    private void cerrar() {
        ((Stage) btnCancelar.getScene().getWindow()).close();
    }
}
