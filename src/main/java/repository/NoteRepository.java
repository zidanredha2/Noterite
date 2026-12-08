package repository;
import database.DatabaseManager;
import model.Note;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NoteRepository {

    public void save(Note note) {

        String sql = """
            INSERT INTO notes(notebook_id, title, content)
            VALUES(?, ?, ?)
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS)) {

            if (note.getNotebookId() == null) {
                statement.setNull(1, Types.INTEGER);
            } else {
                statement.setInt(1, note.getNotebookId());
            }

            statement.setString(2, note.getTitle());
            statement.setString(3, note.getContent());

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    note.setId(keys.getInt(1));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to save note", e);
        }
    }

    public List<Note> findAll() {

        List<Note> notes = new ArrayList<>();

        String sql = """
            SELECT * FROM notes
            WHERE is_deleted = 0
            ORDER BY updated_at DESC
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                notes.add(mapRow(rs));
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to retrieve notes", e);
        }

        return notes;
    }

    public List<Note> findByNotebookId(int notebookId) {

        List<Note> notes = new ArrayList<>();

        String sql = """
            SELECT * FROM notes
            WHERE notebook_id = ? AND is_deleted = 0
            ORDER BY updated_at DESC
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, notebookId);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    notes.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to retrieve notebook notes", e);
        }

        return notes;
    }

    public void update(Note note) {

        String sql = """
            UPDATE notes
            SET notebook_id = ?,
                title = ?,
                content = ?,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            if (note.getNotebookId() == null) {
                statement.setNull(1, Types.INTEGER);
            } else {
                statement.setInt(1, note.getNotebookId());
            }

            statement.setString(2, note.getTitle());
            statement.setString(3, note.getContent());
            statement.setInt(4, note.getId());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to update note", e);
        }
    }

    public void softDelete(int id) {

        String sql = """
            UPDATE notes
            SET is_deleted = 1,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = ?
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Failed to delete note", e);
        }
    }


    public void softDeleteByNotebookId(int notebookId) {

        String sql = """
        UPDATE notes
        SET is_deleted = 1,
            updated_at = CURRENT_TIMESTAMP
        WHERE notebook_id = ?
          AND is_deleted = 0
    """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, notebookId);
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Failed to delete notebook notes", e
            );
        }
    }


    public List<Note> search(String keyword) {

        List<Note> notes = new ArrayList<>();

        String sql = """
            SELECT * FROM notes
            WHERE is_deleted = 0
            AND (title LIKE ? OR content LIKE ?)
            ORDER BY updated_at DESC
        """;

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            String searchTerm = "%" + keyword + "%";

            statement.setString(1, searchTerm);
            statement.setString(2, searchTerm);

            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    notes.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException("Failed to search notes", e);
        }

        return notes;
    }

    private Note mapRow(ResultSet rs) throws SQLException {

        Note note = new Note();

        note.setId(rs.getInt("id"));

        int notebookId = rs.getInt("notebook_id");

        note.setNotebookId(
                rs.wasNull() ? null : notebookId
        );

        note.setTitle(rs.getString("title"));
        note.setContent(rs.getString("content"));

        note.setCreatedAt(
                rs.getTimestamp("created_at").toLocalDateTime()
        );

        note.setUpdatedAt(
                rs.getTimestamp("updated_at").toLocalDateTime()
        );

        note.setDeleted(rs.getInt("is_deleted") == 1);

        return note;
    }
}
