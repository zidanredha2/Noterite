package database;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    private static final String APP_DIRECTORY = "MyNotes";

    private static final Path DB_PATH = Path.of(
      System.getProperty("user.home"),
            ".mynotes",
            "mynotes.db"
    );

    private static final String DB_URL =
            "jdbc:sqlite:" + DB_PATH.toAbsolutePath();

    private DatabaseManager() {}

    public static Connection getConnection() throws SQLException {
        Connection connection = DriverManager.getConnection(DB_URL);

        try (Statement statement = connection.createStatement()){
            statement.execute("PRAGMA foreign_keys = ON");
        }

        return connection;
    }
    private static void addNotebookDeletedColumnIfMissing(
            Connection connection
    ) throws SQLException {

        boolean columnExists = false;

        try (Statement statement = connection.createStatement();
             var result = statement.executeQuery(
                     "PRAGMA table_info(notebooks)"
             )) {

            while (result.next()) {
                if ("is_deleted".equals(result.getString("name"))) {
                    columnExists = true;
                    break;
                }
            }
        }

        if (!columnExists) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("""
                    ALTER TABLE notebooks
                    ADD COLUMN is_deleted INTEGER NOT NULL DEFAULT 0
                    """);
            }
        }
    }
    public static void initializeDatabase() {
        try {
            Files.createDirectories(DB_PATH.getParent());

            try (Connection connection = getConnection();
            Statement statement = connection.createStatement()){
                statement.execute("""
                        CREATE TABLE IF NOT EXISTS notebooks (
                            id INTEGER PRIMARY KEY AUTOINCREMENT,
                            name TEXT NOT NULL,
                            created_at TEXT DEFAULT CURRENT_TIMESTAMP
                        )
                        """);
                addNotebookDeletedColumnIfMissing(connection);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS notes (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        notebook_id INTEGER,
                        title TEXT NOT NULL,
                        content TEXT DEFAULT '',
                        created_at TEXT DEFAULT CURRENT_TIMESTAMP,
                        updated_at TEXT DEFAULT CURRENT_TIMESTAMP,
                        is_deleted INTEGER DEFAULT 0,
                        FOREIGN KEY (notebook_id)
                        REFERENCES notebooks(id)
                        ON DELETE SET NULL
                    )
                """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS tags (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT UNIQUE NOT NULL
                    )
                """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS note_tags (
                        note_id INTEGER NOT NULL,
                        tag_id INTEGER NOT NULL,
                        PRIMARY KEY (note_id, tag_id),
                        FOREIGN KEY (note_id)
                        REFERENCES notes(id) ON DELETE CASCADE,
                        FOREIGN KEY (tag_id)
                        REFERENCES tags(id) ON DELETE CASCADE
                    )
                """);

                System.out.println("Database initialized!");
            }
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to initialize database", e
            );
        }
    }
}
