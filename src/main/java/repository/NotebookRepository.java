package repository;

import database.DatabaseManager;
import model.Notebook;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotebookRepository {

    public void save(Notebook notebook) {

        String sql = "INSERT INTO notebooks(name) VALUES(?)";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, notebook.getName());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    notebook.setId(keys.getInt(1));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to save notebook", e);
        }
    }

    public List<Notebook> findAll() {

        List<Notebook> notebooks = new ArrayList<>();

        String sql = """
            SELECT id, name, created_at
            FROM notebooks
            WHERE is_deleted = 0
            ORDER BY id DESC
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {

                Notebook notebook = new Notebook();

                notebook.setId(rs.getInt("id"));
                notebook.setName(rs.getString("name"));

                Timestamp timestamp =
                        rs.getTimestamp("created_at");

                if (timestamp != null) {
                    notebook.setCreatedAt(timestamp.toLocalDateTime());
                }

                notebooks.add(notebook);
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to retrieve notebooks", e);
        }

        return notebooks;
    }

    public void update(Notebook notebook) {

        String sql = """
            UPDATE notebooks
            SET name = ?
            WHERE id = ?
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, notebook.getName());
            statement.setInt(2, notebook.getId());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to update notebook", e);
        }
    }

    public void delete(int id) {

        String sql = "DELETE FROM notebooks WHERE id = ?";

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete notebook", e);
        }
    }

    public void softDeleteWithNotes(int notebookId) {

        String deleteNotesSql = """
        UPDATE notes
        SET is_deleted = 1,
            updated_at = CURRENT_TIMESTAMP
        WHERE notebook_id = ?
          AND is_deleted = 0
    """;

        String deleteNotebookSql = """
        UPDATE notebooks
        SET is_deleted = 1
        WHERE id = ?
          AND is_deleted = 0
    """;

        try (Connection connection = DatabaseManager.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Soft-delete all notes belonging to this notebook
                try (PreparedStatement notesStatement =
                             connection.prepareStatement(deleteNotesSql)) {

                    notesStatement.setInt(1, notebookId);
                    notesStatement.executeUpdate();
                }

                // Soft-delete the notebook
                try (PreparedStatement notebookStatement =
                             connection.prepareStatement(deleteNotebookSql)) {

                    notebookStatement.setInt(1, notebookId);

                    int affectedRows = notebookStatement.executeUpdate();

                    if (affectedRows == 0) {
                        throw new SQLException(
                                "Notebook not found or already deleted"
                        );
                    }
                }

                connection.commit();

            } catch (SQLException e) {

                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Failed to delete notebook and its notes", e
            );
        }
    }
}
