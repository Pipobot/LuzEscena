package cl.luzescena.dao.impl;

import cl.luzescena.config.ConexionBD;
import cl.luzescena.dao.OrganizadorDAO;
import cl.luzescena.exception.PersistenciaException;
import cl.luzescena.exception.ValidacionException;
import cl.luzescena.model.Organizador;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Implementación MySQL de OrganizadorDAO. Todo el SQL usa PreparedStatement con parámetros. */
public class OrganizadorDAOMySQL implements OrganizadorDAO {

    private static final String SELECT = "SELECT codigo, nombre, correo FROM organizador";
    private static final String INSERT = "INSERT INTO organizador (codigo, nombre, correo) VALUES (?, ?, ?)";
    private static final String UPDATE = "UPDATE organizador SET nombre = ?, correo = ? WHERE codigo = ?";
    private static final String DELETE = "DELETE FROM organizador WHERE codigo = ?";

    private final ConexionBD conexion;

    public OrganizadorDAOMySQL(ConexionBD conexion) {
        this.conexion = conexion;
    }

    @Override
    public void insertar(Organizador organizador) throws PersistenciaException {
        try (Connection con = conexion.abrir();
             PreparedStatement ps = con.prepareStatement(INSERT)) {
            ps.setString(1, organizador.getCodigo());
            ps.setString(2, organizador.getNombre());
            ps.setString(3, organizador.getCorreo());
            verificarUnaFila(ps.executeUpdate(), "registrar el organizador " + organizador.getCodigo());
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo registrar el organizador " + organizador.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void actualizar(Organizador organizador) throws PersistenciaException {
        try (Connection con = conexion.abrir();
             PreparedStatement ps = con.prepareStatement(UPDATE)) {
            ps.setString(1, organizador.getNombre());
            ps.setString(2, organizador.getCorreo());
            ps.setString(3, organizador.getCodigo());
            verificarUnaFila(ps.executeUpdate(), "actualizar el organizador " + organizador.getCodigo());
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo actualizar el organizador " + organizador.getCodigo() + ": " + e.getMessage(), e);
        }
    }

    @Override
    public void eliminar(String codigo) throws PersistenciaException {
        try (Connection con = conexion.abrir();
             PreparedStatement ps = con.prepareStatement(DELETE)) {
            ps.setString(1, codigo);
            verificarUnaFila(ps.executeUpdate(), "eliminar el organizador " + codigo);
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudo eliminar el organizador " + codigo + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Organizador> buscarPorCodigo(String codigo) throws PersistenciaException {
        List<Organizador> encontrados = consultar(SELECT + " WHERE codigo = ?", codigo);
        return encontrados.isEmpty() ? Optional.empty() : Optional.of(encontrados.get(0));
    }

    @Override
    public List<Organizador> listarTodos() throws PersistenciaException {
        return consultar(SELECT + " ORDER BY codigo", null);
    }

    private List<Organizador> consultar(String sql, String parametro) throws PersistenciaException {
        List<Organizador> lista = new ArrayList<>();
        try (Connection con = conexion.abrir();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setString(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Organizador(rs.getString("codigo"), rs.getString("nombre"), rs.getString("correo")));
                }
            }
        } catch (SQLException e) {
            throw new PersistenciaException("No se pudieron consultar los organizadores: " + e.getMessage(), e);
        } catch (ValidacionException e) {
            throw new PersistenciaException("Hay un organizador con datos inconsistentes en la base de datos: " + e.getMessage(), e);
        }
        return lista;
    }

    private static void verificarUnaFila(int filas, String operacion) throws PersistenciaException {
        if (filas != 1) {
            throw new PersistenciaException("No se pudo " + operacion + ": se esperaba afectar 1 fila y se afectaron " + filas + ".");
        }
    }
}
