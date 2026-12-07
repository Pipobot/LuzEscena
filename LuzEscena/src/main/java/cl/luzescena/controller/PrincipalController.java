package cl.luzescena.controller;

import cl.luzescena.exception.PersistenciaException;
import cl.luzescena.exception.ValidacionException;
import cl.luzescena.model.ReservaIluminacion;
import cl.luzescena.repository.LuzEscenaRepository;
import cl.luzescena.util.Alertas;
import cl.luzescena.util.Formato;
import cl.luzescena.util.Vistas;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controlador de la vista principal: lista, busca, edita, elimina y avanza de estado las solicitudes.
 * Solo se comunica con el Repository; nunca con el DAO ni con SQL.
 */
public class PrincipalController {

    @FXML private TextField txtBuscar;
    @FXML private TableView<ReservaIluminacion> tblSolicitudes;
    @FXML private TableColumn<ReservaIluminacion, String> colCodigo;
    @FXML private TableColumn<ReservaIluminacion, String> colTipo;
    @FXML private TableColumn<ReservaIluminacion, String> colOrganizador;
    @FXML private TableColumn<ReservaIluminacion, String> colEstado;
    @FXML private TableColumn<ReservaIluminacion, Number> colValor;
    @FXML private Label lblResumen;
    @FXML private Label lblMensaje;

    /** Colección observable que alimenta la tabla (RF2). */
    private final ObservableList<ReservaIluminacion> solicitudes = FXCollections.observableArrayList();
    private LuzEscenaRepository repository;

    @FXML
    private void initialize() {
        configurarColumnas();
        configurarEstilosPorEstado();
        configurarBusqueda();
        tblSolicitudes.getSelectionModel().selectedItemProperty()
                .addListener((observable, anterior, actual) -> mostrarResumen(actual));
        mostrarResumen(null);
    }

    /** Recibe el Repository desde la clase de inicio y carga los datos de la base. */
    public void setRepository(LuzEscenaRepository repository) {
        this.repository = repository;
        if (cargarSolicitudes()) {
            mostrarMensaje(solicitudes.size() + " solicitud(es) cargada(s) desde la base de datos.");
        }
    }

    // ------------------------------------------------------------------ configuración de la tabla

    private void configurarColumnas() {
        colCodigo.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().getCodigo()));
        colTipo.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().getTipo().getEtiqueta()));
        colOrganizador.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().getOrganizador().toString()));
        colEstado.setCellValueFactory(celda -> new SimpleStringProperty(celda.getValue().getEstado().getEtiqueta()));
        // El valor se calcula con calcularValor(): cada subtipo aplica su propia fórmula (polimorfismo).
        colValor.setCellValueFactory(celda -> new SimpleIntegerProperty(celda.getValue().calcularValor()));
        colValor.setCellFactory(columna -> new TableCell<>() {
            @Override
            protected void updateItem(Number valor, boolean vacia) {
                super.updateItem(valor, vacia);
                setText(vacia || valor == null ? null : Formato.pesos(valor.intValue()));
                setAlignment(Pos.CENTER_RIGHT);
            }
        });
    }

    /** I2: cada estado tiene un estilo distinto en las filas de la tabla. */
    private void configurarEstilosPorEstado() {
        tblSolicitudes.setRowFactory(tabla -> new TableRow<>() {
            @Override
            protected void updateItem(ReservaIluminacion solicitud, boolean vacia) {
                super.updateItem(solicitud, vacia);
                getStyleClass().removeAll("fila-pendiente", "fila-en-proceso", "fila-finalizada");
                if (!vacia && solicitud != null) {
                    getStyleClass().add(solicitud.getEstado().getClaseCss());
                }
            }
        });
    }

    /** RF3: la búsqueda se aplica en tiempo real, sin botón de confirmación. */
    private void configurarBusqueda() {
        FilteredList<ReservaIluminacion> filtradas = new FilteredList<>(solicitudes, solicitud -> true);
        txtBuscar.textProperty().addListener((observable, anterior, nuevo) ->
                filtradas.setPredicate(solicitud -> solicitud.coincideCon(nuevo)));
        SortedList<ReservaIluminacion> ordenadas = new SortedList<>(filtradas);
        ordenadas.comparatorProperty().bind(tblSolicitudes.comparatorProperty());
        tblSolicitudes.setItems(ordenadas);
    }

    // ------------------------------------------------------------------ acciones de los botones

    @FXML
    private void onNueva() {
        if (abrirFormulario(null)) {
            cargarSolicitudes();
            mostrarMensaje("Solicitud registrada correctamente.");
        }
    }

    @FXML
    private void onEditar() {
        ReservaIluminacion seleccionada = exigirSeleccion("editar");
        if (seleccionada == null) {
            return;
        }
        if (seleccionada.getEstado().esFinal()) {
            Alertas.advertencia("Solicitud finalizada",
                    "La solicitud " + seleccionada.getCodigo() + " está Finalizada y no puede editarse.");
            return;
        }
        String codigo = seleccionada.getCodigo();
        if (abrirFormulario(seleccionada)) {
            cargarSolicitudes();
            seleccionarPorCodigo(codigo);
            mostrarMensaje("Solicitud " + codigo + " actualizada correctamente.");
        }
    }

    @FXML
    private void onEliminar() {
        ReservaIluminacion seleccionada = exigirSeleccion("eliminar");
        if (seleccionada == null) {
            return;
        }
        if (seleccionada.getEstado().esFinal()) {
            Alertas.advertencia("Solicitud finalizada",
                    "La solicitud " + seleccionada.getCodigo() + " está Finalizada y no puede eliminarse.");
            return;
        }
        boolean confirmado = Alertas.confirmar("Eliminar solicitud",
                "¿Desea eliminar esta solicitud?\n\n" + seleccionada.obtenerResumen());
        if (!confirmado) {
            return;
        }
        try {
            repository.eliminar(seleccionada.getCodigo());
            cargarSolicitudes();
            mostrarMensaje("Solicitud " + seleccionada.getCodigo() + " eliminada correctamente.");
        } catch (ValidacionException e) {
            Alertas.advertencia("No se pudo eliminar", e.getMessage());
        } catch (PersistenciaException e) {
            Alertas.error("Error de base de datos", e.getMessage());
            mostrarMensaje("No se pudo eliminar la solicitud " + seleccionada.getCodigo() + ".");
        }
    }

    /** R1: avanza la solicitud seleccionada al estado siguiente. */
    @FXML
    private void onAvanzarEstado() {
        ReservaIluminacion seleccionada = exigirSeleccion("avanzar de estado");
        if (seleccionada == null) {
            return;
        }
        String codigo = seleccionada.getCodigo();
        try {
            ReservaIluminacion actualizada = repository.avanzarEstado(codigo);
            cargarSolicitudes();
            seleccionarPorCodigo(codigo);
            mostrarMensaje("La solicitud " + codigo + " ahora está " + actualizada.getEstado().getEtiqueta() + ".");
        } catch (ValidacionException e) {
            Alertas.advertencia("No se pudo avanzar el estado", e.getMessage());
        } catch (PersistenciaException e) {
            Alertas.error("Error de base de datos", e.getMessage());
            mostrarMensaje("No se pudo cambiar el estado de la solicitud " + codigo + ".");
        }
    }

    @FXML
    private void onActualizar() {
        if (cargarSolicitudes()) {
            mostrarMensaje("Datos actualizados: " + solicitudes.size() + " solicitud(es).");
        }
    }

    // ------------------------------------------------------------------ apoyo

    /** Vuelve a leer las solicitudes desde la base de datos. Devuelve false si falla. */
    private boolean cargarSolicitudes() {
        if (repository == null) {
            return false;
        }
        try {
            solicitudes.setAll(repository.listarSolicitudes());
            return true;
        } catch (PersistenciaException e) {
            Alertas.error("Error de base de datos", e.getMessage());
            mostrarMensaje("No se pudieron cargar los datos desde la base de datos.");
            return false;
        }
    }

    /** Abre el formulario secundario. Devuelve true si la persona guardó los cambios. */
    private boolean abrirFormulario(ReservaIluminacion reserva) {
        try {
            FXMLLoader cargador = new FXMLLoader(getClass().getResource("/fxml/formulario-reserva.fxml"));
            Parent raiz = cargador.load();
            FormularioReservaController formulario = cargador.getController();
            formulario.configurar(repository, reserva);   // transferencia de datos entre controladores

            Stage ventana = new Stage();
            ventana.initOwner(tblSolicitudes.getScene().getWindow());
            ventana.initModality(Modality.WINDOW_MODAL);
            ventana.setTitle(reserva == null ? "Nueva solicitud" : "Editar solicitud " + reserva.getCodigo());
            Scene escena = new Scene(raiz);
            Vistas.aplicarEstilos(escena);
            ventana.setScene(escena);
            ventana.setResizable(false);
            ventana.showAndWait();
            return formulario.isGuardado();
        } catch (IOException e) {
            Alertas.error("Error de la aplicación", "No se pudo abrir el formulario: " + e.getMessage());
            return false;
        }
    }

    private ReservaIluminacion exigirSeleccion(String accion) {
        ReservaIluminacion seleccionada = tblSolicitudes.getSelectionModel().getSelectedItem();
        if (seleccionada == null) {
            Alertas.informacion("Sin selección", "Seleccione una solicitud de la tabla para " + accion + ".");
        }
        return seleccionada;
    }

    private void seleccionarPorCodigo(String codigo) {
        for (ReservaIluminacion solicitud : tblSolicitudes.getItems()) {
            if (solicitud.getCodigo().equals(codigo)) {
                tblSolicitudes.getSelectionModel().select(solicitud);
                tblSolicitudes.scrollTo(solicitud);
                return;
            }
        }
    }

    private void mostrarResumen(ReservaIluminacion solicitud) {
        lblResumen.setText(solicitud == null
                ? "Seleccione una solicitud para ver su resumen."
                : solicitud.obtenerResumen());
    }

    private void mostrarMensaje(String mensaje) {
        lblMensaje.setText(mensaje);
    }
}
