# Noterite

**A lightweight desktop Markdown notes application built with JavaFX, Java, and SQLite.**

Noterite is a personal knowledge management application designed to make writing, organizing, and managing notes simple. It features a Markdown editor with a live preview, notebook-based organization, and local SQLite storage.

## Features

- **Markdown Editor** – Write notes using Markdown syntax.
- **Live Preview** – Preview rendered Markdown while editing.
- **Notebook Organization** – Organize notes into separate notebooks.
- **SQLite Database** – Store notes and notebooks locally.
- **Search Notes** – Find notes quickly.
- **Note Management** – Create, edit, and delete notes.
- **Notebook Management** – Create and delete notebooks.
- **Markdown Extensions**
  - Tables
  - Task lists
  - Strikethrough
  - Automatic link detection
- **Dark Preview** – Comfortable Markdown preview styling.
- **External Links** – Open HTTP and HTTPS links in your default browser.
- **Desktop Application** – Runs as a standalone Windows application with a bundled Java runtime.

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Core application language |
| JavaFX 21 | Desktop user interface |
| JavaFX WebView | Markdown preview |
| SQLite | Local database |
| SQLite JDBC | Database connectivity |
| Flexmark | Markdown parsing and rendering |
| Maven | Dependency and build management |
| jpackage | Native application packaging |

## Project Structure

```text
Noterite/
├── src/
│   └── main/
│       ├── java/
│       │   ├── controller/
│       │   │   └── MainController.java
│       │   ├── database/
│       │   │   └── DatabaseManager.java
│       │   ├── model/
│       │   │   ├── Note.java
│       │   │   ├── Notebook.java
│       │   │   └── NotebookTreeItem.java
│       │   ├── repository/
│       │   │   ├── NoteRepository.java
│       │   │   └── NotebookRepository.java
│       │   ├── service/
│       │   │   └── MarkdownService.java
│       │   └── Main.java
│       └── resources/
│           └── css/
│               └── styles.css
├── pom.xml
└── README.md
```

## Architecture

Noterite follows a simple layered architecture:

```text
        JavaFX UI
            |
      MainController
            |
     ┌──────┴──────┐
     |             |
 Repositories  MarkdownService
     |
 DatabaseManager
     |
    SQLite
```

- **Controller:** Handles UI interactions and application logic.
- **Repository:** Handles note and notebook database operations.
- **Service:** Handles Markdown conversion and rendering.
- **Database:** Manages SQLite connections and database initialization.
- **Model:** Represents notes, notebooks, and notebook tree items.

## Getting Started

### Prerequisites

- JDK 21 or later
- Apache Maven
- Git

### Clone the Repository

```bash
git clone https://github.com/YOUR_USERNAME/Noterite.git
cd Noterite
```

### Run the Application

```bash
mvn clean javafx:run
```

### Build the Application

```bash
mvn clean package
```

## Database

Noterite uses SQLite for persistent local storage.

The database is created automatically when the application starts.

Default database location on Windows:

```text
C:\Users\<username>\.mynotes\mynotes.db
```

The database is stored outside the application installation directory, allowing notes to persist independently of application updates or reinstallation.

## Packaging

Noterite uses `jpackage` to create a standalone Windows application with a bundled Java runtime.

Example:

```powershell
jpackage `
    --type app-image `
    --name Noterite `
    --app-version 1.0.0 `
    --input target\package `
    --main-jar Noterite-1.0-SNAPSHOT.jar `
    --main-class Main `
    --module-path target\javafx-modules `
    --add-modules java.sql,javafx.controls,javafx.fxml,javafx.web,javafx.media `
    --dest target\dist
```

The generated application image includes the launcher, application dependencies, and bundled runtime. Distribute the complete `Noterite` directory rather than the executable alone.

## Roadmap

Potential future improvements:

- [ ] Tags and note categorization
- [ ] Note pinning and favorites
- [ ] Keyboard shortcuts
- [ ] Export notes to Markdown and PDF
- [ ] Import existing Markdown files
- [ ] Improved search and filtering
- [ ] Backup and restore functionality
- [ ] Customizable themes
- [ ] Cross-platform packaging for Linux and macOS

## Contributing

Contributions, suggestions, and bug reports are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Commit your changes.
4. Open a pull request.

## License

This project is currently distributed without a specified open-source license.
