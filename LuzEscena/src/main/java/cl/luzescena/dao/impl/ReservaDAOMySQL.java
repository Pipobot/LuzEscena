package cl.luzescena.dao.impl;

import cl.luzescena.config.ConexionBD;
import cl.luzescena.dao.ReservaDAO;
import cl.luzescena.exception.PersistenciaException;
import cl.luzescena.exception.ValidacionException;
import cl.luzescena.model.EstadoSolicitud;
import cl.luzescena.model.FocoLED;
import cl.luzescena.model.MontajeFoco;
import cl.luzescena.model.Organizador;
import cl.luzescena.model.Proyector;
import cl.luzescena.model.ResolucionProyector;
import cl.luzescena.model.ReservaIluminacion;
import cl.luzescena.model.SoporteProyector;
import cl.luzescena.model.TipoSolicitud;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementación MySQL de ReservaDAO.
 *
 * Los subtipos se guardan en tablas separadas (foco_led, proyector) ligadas a reserva_iluminacion
 * por la misma clave. Las operaciones que tocan más de una tabla se ejecutan en una transacción.
 */
public class ReservaDAOMySQL implements ReservaDAO {

    private static final String SELECT = """
            SELECT r.codigo, r.descripcion, r.cantidad_jornadas, r.estado, r.tipo,
                   o.codigo AS org_codigo, o.nombre AS org_nombre, o.correo AS org_correo,
                   f.potencia_watts, f.montaje,
                   p.resolucion, p.soporte
            FROM reserva_iluminacion r
            JOIN organizador o ON o.codigo = r.codigo_organizador
            LEFT JOIN foco_led f ON f.codigo = r.codigo
            LEFT JOIN proyector p ON p.codigo = r.codigo
            """;

    private static final String INSERT_BASE =
            "INSERT INTO reserva_iluminacion (codigo, descripcion, cantidad_jornadas, estado, tipo, codigo_organizador) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String INSERT_FOCO =
            "INSERT INTO foco_led (codigo, potencia_watts, montaje) VALUES (?, ?, ?)";
    private static final String INSERT_PROYECTOR =
            "INSERT INTO proyector (codigo, resolucion, soporte) VALUES (?, ?, ?)";
    private static final String UPDATE_BASE =
            "UPDATE reserva_iluminacion SET descripcion = ?, cantidad_jornadas = ?, estado = ?, tipo = ?, "
                    + "codigo_organizador = ? WHERE codigo = ?";
    private static final String DELETE_FOCO = "DELETE FROM foco_led WHERE codigo = ?";
    private static final String DELETE_PROYECTOR = "DELETE FROM proyector WHERE codigo = ?";
    private static final String DELETE_BASE = "DELETE FROM reserva_iluminacion WHERE codigo = ?";

    private final ConexionBD conexion;

    public ReservaDAOMySQL(ConexionBD conexion) {
        this.conexion = conexion;
    }

    // ------------------------------------------------------------------ INSERT

    @Override
    public void insertar(ReservaIluminacion reserva) throws PersistenciaException {
        Connection con = null;
        try {
            con = conexion.abrir();
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(INSERT_BASE)) {
                ps.setString(1, reserva.getCodigo());
                ps.setString(2, reserva.getDescripcion());
                ps.setInt(3, reserva.getCantidadJornadas());
                ps.setString(4, reserva.getEstado().name());
                ps.setString(5, reserva.getTipo().name());
                ps.setString(6, reserva.getOrganizador().getCodigo());
                verificarUnaFila(ps.executeUpdate(), "registrar la solicitud " + reserva.getCodigo());
            }
            insertarDetalle(con, reserva);
            con.commit();
        } catch (SQLException e) {
            deshacer(con);
            throw new PersistenciaException("No se pudo registrar la solicitud " + reserva.getCodigo() + ": " + e.getMessage(), e);
        } catch (PersistenciaException e) {
            deshacer(con);
            throw e;
        } finally {
            ConexionBD.cerrar(con);
        }
    }

    // ------------------------------------------------------------------ UPDATE

    @Override
    public void actualizar(ReservaIluminacion reserva) throws PersistenciaException {
        Connection con = null;
        try {
            con = conexion.abrir();
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(UPDATE_BASE)) {
                ps.setString(1, reserva.getDescripcion());
                ps.setInt(2, reserva.getCantidadJornadas());
                ps.setString(3, reserva.getEstado().name());
                ps.setString(4, reserva.getTipo().name());
                ps.setString(5, reserva.getOrganizador().getCodigo());
                ps.setString(6, reserva.getCodigo());
                verificarUnaFila(ps.executeUpdate(), "actualizar la solicitud " + reserva.getCodigo());
            }
            // Si cambió el tipo, el detalle anterior se descarta y se vuelve a insertar el del tipo actual.
            borrarDetalle(con, DELETE_FOCO, reserva.getCodigo());
            borrarDetalle(con, DELETE_PROYECTOR, reserva.getCodigo());
            insertarDetalle(con, reserva);
            con.commit();
        } catch (SQLException e) {
            deshacer(con);
            throw new PersistenciaException("No se pudo actualizar la solicitud " + reserva.getCodigo() + ": " + e.getMessage(), e);
        } catch (PersistenciaException e) {
            deshacer(con);
            throw e;
        } finally {
            ConexionBD.cerrar(con);
        }
    }

    // ------------------------------------------------------------------ DELETE

    @Override
    public void eliminar(String codigo) throws PersistenciaException {
        // foco_led y proyector se eliminan solos por ON DELETE CASCADE.
        try (Connection con = conexion.abrir();
             PreparedStatement ps = con.prepareStatement(DELETE_BASE)) {
            ps.setString(1, codigo);
            verificarUnaFila(ps.executeUpdate(), "eliminar la solicitud " + codigo);
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar la solicitud " + codigo + ": " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------ SELECT

    @Override
    public Optional<ReservaIluminacion> buscarPorCodigo(String codigo) throws PersistenciaException {
        List<ReservaIluminacion> encontradas = consultar(SELECT + "WHERE r.codigo = ?", codigo);
        return encontradas.isEmpty() ? Optional.empty() : Optional.of(encontradas.get(0));
    }

    @Override
    public List<ReservaIluminacion> buscarPorOrganizador(String codigoOrganizador) throws PersistenciaException {
        return consultar(SELECT + "WHERE r.codigo_organizador = ? ORDER BY r.codigo", codigoOrganizador);
    }

    @Override
    public List<ReservaIluminacion> listarTodos() throws PersistenciaException {
        return consultar(SELECT + "ORDER BY r.codigo", null);
    }

    // ------------------------------------------------------------------ apoyo

    private List<ReservaIluminacion> consultar(String sql, String parametro) throws PersistenciaException {
        List<ReservaIluminacion> lista = new ArrayList<>();
        try (Connection con = conexion.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setString(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudieron consultar las solicitudes: " + e.getMessage(), e);
        } catch (ValidacionException | IllegalArgumentException e) {
            throw new PersistenciaException("Hay una solicitud con datos inconsistentes en la base de datos: " + e.getMessage(), e);
        }
        return lista;
    }

    /** Crea el subtipo correcto (FocoLED o Proyector) según la columna tipo. */
    private ReservaIluminacion mapear(ResultSet rs) throws SQLException, ValidacionException {
        Organizador organizador = new Organizador(rs.getString("org_codigo"), rs.getString("org_nombre"), rs.getString("org_correo"));
        TipoSolicitud tipo = TipoSolicitud.valueOf(rs.getString("tipo"));
        EstadoSolicitud estado = EstadoSolicitud.valueOf(rs.getString("estado"));
        String codigo = rs.getString("codigo");
        String descripcion = rs.getString("descripcion");
        int jornadas = rs.getInt("cantidad_jornadas");

        return switch (tipo) {
            case FOCO_LED -> new FocoLED(codigo, descripcion, jornadas, estado, organizador,
                    rs.getInt("potencia_watts"), MontajeFoco.valueOf(rs.getString("montaje")));
            case PROYECTOR -> new Proyector(codigo, descripcion, jornadas, estado, organizador,
                    ResolucionProyector.valueOf(rs.getString("resolucion")), SoporteProyector.valueOf(rs.getString("soporte")));
        };
    }

    private void insertarDetalle(Connection con, ReservaIluminacion reserva) throws SQLException, PersistenciaException {
        if (reserva instanceof FocoLED foco) {
            try (PreparedStatement ps = con.prepareStatement(INSERT_FOCO)) {
                ps.setString(1, foco.getCodigo());
                ps.setInt(2, foco.getPotenciaWatts());
                ps.setString(3, foco.getMontaje().name());
                verificarUnaFila(ps.executeUpdate(), "guardar los datos del FocoLED " + foco.getCodigo());
            }
        } else if (reserva instanceof Proyector proyector) {
            try (PreparedStatement ps = con.prepareStatement(INSERT_PROYECTOR)) {
                ps.setString(1, proyector.getCodigo());
                ps.setString(2, proyector.getResolucion().name());
                ps.setString(3, proyector.getSoporte().name());
                verificarUnaFila(ps.executeUpdate(), "guardar los datos del Proyector " + proyector.getCodigo());
            }
        } else {
            throw new PersistenciaException("Tipo de solicitud no soportado: " + reserva.getClass().getSimpleName());
        }
    }

    private void borrarDetalle(Connection con, String sql, String codigo) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigo);
            ps.executeUpdate();
        }
    }

    private void deshacer(Connection con) {
        if (con != null) {
            try {
                con.rollback();
            } catch (SQLException e) {
                System.err.println("No se pudo deshacer la transacción: " + e.getMessage());
            }
        }
    }

    private static void verificarUnaFila(int filas, String operacion) throws PersistenciaException {
        if (filas != 1) {
            throw new PersistenciaException("No se pudo " + operacion + ": se esperaba afectar 1 fila y se afectaron " + filas + ".");
        }
    }
}
