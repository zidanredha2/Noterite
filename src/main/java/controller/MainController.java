package controller;

import javafx.animation.PauseTransition;
import javafx.util.Duration;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;

import java.awt.Desktop;
import java.net.URI;
import javafx.scene.control.Label;

import model.Note;
import model.Notebook;
import model.NotebookTreeItem;
import repository.NoteRepository;
import repository.NotebookRepository;
import service.MarkdownService;

import java.util.List;

public class MainController {

    private TextArea contentArea;
    private TextField titleField;
    private WebView markdownPreview;

    private final PauseTransition autosaveTimer =
            new PauseTransition(Duration.millis(800));
    private final MarkdownService markdownService =
            new MarkdownService();

    private final NoteRepository noteRepository =
            new NoteRepository();

    private final NotebookRepository notebookRepository =
            new NotebookRepository();

    private final ObservableList<Note> notes =
            FXCollections.observableArrayList();

    private TreeView<String> notebookTree;
    private ListView<Note> noteList;

    private Note selectedNote;
    private Integer selectedNotebookId;

    private boolean loadingNote = false;

    private void scheduleAutosave() {

        if (selectedNote == null || loadingNote) {
            return;
        }

        autosaveTimer.playFromStart();
    }

    private void configureExternalLinks() {

        WebEngine engine = markdownPreview.getEngine();

        engine.locationProperty().addListener((observable, oldLocation, newLocation) -> {

            if (newLocation == null || newLocation.equals("about:blank")) {
                return;
            }

            // Only handle actual web links
            if (newLocation.startsWith("http://") ||
                    newLocation.startsWith("https://")) {

                try {
                    Desktop.getDesktop().browse(new URI(newLocation));
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // Return WebView to its original preview
                Platform.runLater(this::updateMarkdownPreview);
            }
        });
    }

    private void updateMarkdownPreview() {

        if (contentArea == null || markdownPreview == null) {
            return;
        }

        String markdown = contentArea.getText();

        String html = markdownService.toHtml(markdown);

        String page = """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <style>
                body {
                    background-color: #1e1e1e;
                    color: #dddddd;
                    font-family: "Segoe UI", Arial, sans-serif;
                    padding: 20px;
                    line-height: 1.6;
                }

                h1, h2, h3, h4 {
                    color: #ffffff;
                }

                code {
                    background-color: #333333;
                    color: #e0e0e0;
                    padding: 3px 6px;
                    border-radius: 4px;
                }

                pre {
                    background-color: #2d2d30;
                    padding: 12px;
                    border-radius: 6px;
                    overflow-x: auto;
                }

                pre code {
                    background-color: transparent;
                    padding: 0;
                }

                blockquote {
                    border-left: 4px solid #007acc;
                    padding-left: 12px;
                    color: #aaaaaa;
                    margin-left: 0;
                }

                a {
                    color: #4daafc;
                }

                table {
                    border-collapse: collapse;
                    width: 100%;
                }

                th, td {
                    border: 1px solid #555555;
                    padding: 8px;
                }

                th {
                    background-color: #333333;
                }

                hr {
                    border: 1px solid #444444;
                }
            </style>
        </head>
        <body>
            {{MARKDOWN_CONTENT}}
        </body>
        </html>
        """;

        page = page.replace("{{MARKDOWN_CONTENT}}", html);

        markdownPreview.getEngine().loadContent(page);
    }



    public BorderPane createView() {

        BorderPane root = new BorderPane();

        // Top toolbar
        HBox toolbar = createToolbar();

        // Three-panel layout
        VBox sidebar = createSidebar();
        VBox notesPanel = createNotesPanel();
        VBox editorPanel = createEditorPanel();
        autosaveTimer.setOnFinished(event -> saveCurrentNote());

        SplitPane mainSplit = new SplitPane(
                sidebar,
                notesPanel,
                editorPanel
        );

        mainSplit.setDividerPositions(0.20, 0.45);

        root.setTop(toolbar);
        root.setCenter(mainSplit);

        contentArea.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    if (!loadingNote) {
                        updateMarkdownPreview();
                        scheduleAutosave();
                    }
                }
        );

        titleField.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    if (!loadingNote) {
                        scheduleAutosave();
                    }
                }
        );

        // Load data
        loadNotebooks();
        loadNotes();

        updateMarkdownPreview();

        return root;
    }




    // Toolbar
    private HBox createToolbar() {

        Label appName = new Label("Noterite");

        Button newNotebook = new Button("+ Notebook");
        Button newNote = new Button("+ Note");
        Button deleteNote = new Button("Delete Note");
        Button deleteNotebook = new Button("Delete Notebook");

        deleteNotebook.setOnAction(e -> deleteNotebook());
        TextField searchField = new TextField();
        searchField.setPromptText("Search notes...");

        searchField.textProperty().addListener(
                (obs, oldValue, newValue) -> searchNotes(newValue)
        );

        newNotebook.setOnAction(e -> createNotebook());
        newNote.setOnAction(e -> createNote());
        deleteNote.setOnAction(e -> deleteNote());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox toolbar = new HBox(
                10, appName, newNotebook, newNote,
                deleteNote, deleteNotebook, spacer, searchField
        );

        toolbar.setPadding(new Insets(12));

        return toolbar;
    }

    // Notebook sidebar

    private VBox createSidebar() {

        Label heading = new Label("NOTEBOOKS");

        notebookTree = new TreeView<>();
        notebookTree.setShowRoot(false);

        notebookTree.setRoot(new TreeItem<>("Root"));

        notebookTree.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldItem, newItem) -> {

                    if (!(newItem instanceof NotebookTreeItem selected)) {
                        return;
                    }

                    if (selectedNote != null) {
                        saveCurrentNote();
                    }

                    selectedNotebookId = selected.getNotebookId();

                    selectedNote = null;

                    loadNotes();
                    displayNote(null);
                });

        VBox sidebar = new VBox(10, heading, notebookTree);
        sidebar.setPadding(new Insets(12));

        VBox.setVgrow(notebookTree, Priority.ALWAYS);

        return sidebar;
    }


    // Notes list

    private VBox createNotesPanel() {

        Label heading = new Label("NOTES");

        noteList = new ListView<>(notes);

        noteList.setCellFactory(list -> new ListCell<>() {

            @Override
            protected void updateItem(Note note, boolean empty) {

                super.updateItem(note, empty);

                if (empty || note == null) {
                    setText(null);
                } else {
                    setText(note.getTitle());
                }
            }
        });

        noteList.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, oldNote, newNote) -> {

                    if (oldNote != null && oldNote != newNote) {
                        saveCurrentNote();
                    }

                    selectedNote = newNote;

                    displayNote(newNote);
                });

        VBox panel = new VBox(10, heading, noteList);
        panel.setPadding(new Insets(12));

        VBox.setVgrow(noteList, Priority.ALWAYS);

        return panel;
    }


    // Note editor

    private VBox createEditorPanel() {

        VBox editor = new VBox(10);
        editor.setPadding(new Insets(12));

        // Note title
        titleField = new TextField();
        titleField.setPromptText("Note title");
        titleField.setStyle(
                "-fx-font-size: 20px; -fx-font-weight: bold;"
        );

        // Markdown editor
        contentArea = new TextArea();
        contentArea.setPromptText("Write Markdown here...");
        contentArea.setWrapText(true);

        // Markdown preview
        markdownPreview = new WebView();
        configureExternalLinks();
        markdownPreview.setPrefWidth(400);
        markdownPreview.setMinWidth(200);
        // Editor + Preview
        SplitPane writingPane = new SplitPane(
                contentArea,
                markdownPreview
        );

        writingPane.setDividerPositions(0.5);

        VBox.setVgrow(writingPane, Priority.ALWAYS);

        editor.getChildren().addAll(
                titleField,
                writingPane
        );

        return editor;
    }




    private void loadNotebooks() {

        // Create a root item if one doesn't exist
        if (notebookTree.getRoot() == null) {
            notebookTree.setRoot(new TreeItem<>("Notebooks"));
        }

        TreeItem<String> rootItem = notebookTree.getRoot();
        rootItem.getChildren().clear();

        // All Notes
        NotebookTreeItem allNotes =
                new NotebookTreeItem("All Notes", null);

        rootItem.getChildren().add(allNotes);

        // Load notebooks from database
        for (Notebook notebook : notebookRepository.findAll()) {

            NotebookTreeItem item = new NotebookTreeItem(
                    notebook.getName(),
                    notebook.getId()
            );

            rootItem.getChildren().add(item);
        }

        rootItem.setExpanded(true);

        // Select All Notes by default
        notebookTree.getSelectionModel().select(allNotes);
    }



    private void loadNotes() {

        List<Note> result =
                selectedNotebookId == null
                        ? noteRepository.findAll()
                        : noteRepository.findByNotebookId(
                        selectedNotebookId
                );

        notes.setAll(result);
    }

    private void displayNote(Note note) {

        loadingNote = true;

        if (note == null) {
            titleField.clear();
            contentArea.clear();
        } else {
            titleField.setText(note.getTitle());
            contentArea.setText(note.getContent());
        }

        loadingNote = false;

        updateMarkdownPreview();
    }

    private void createNotebook() {

        TextInputDialog dialog =
                new TextInputDialog();

        dialog.setTitle("New Notebook");
        dialog.setHeaderText("Create a notebook");
        dialog.setContentText("Notebook name:");

        dialog.showAndWait().ifPresent(name -> {

            if (!name.isBlank()) {

                notebookRepository.save(
                        new Notebook(name.trim())
                );

                loadNotebooks();
            }
        });
    }

    private void createNote() {

        if (selectedNote != null) {
            saveCurrentNote();
        }

        Note note = new Note(
                selectedNotebookId,
                "Untitled",
                ""
        );

        noteRepository.save(note);

        loadNotes();

        noteList.getSelectionModel().select(note);
    }

    private void saveCurrentNote() {

        autosaveTimer.stop();

        if (selectedNote == null || loadingNote) {
            return;
        }

        selectedNote.setTitle(titleField.getText());
        selectedNote.setContent(contentArea.getText());

        noteRepository.update(selectedNote);

        // Refresh note title in the list
        noteList.refresh();
    }

    private void deleteNote() {

        if (selectedNote == null) return;

        autosaveTimer.stop();

        noteRepository.softDelete(selectedNote.getId());

        selectedNote = null;

        displayNote(null);

        loadNotes();
    }

    private void showAlert() {

        Alert alert = new Alert(Alert.AlertType.INFORMATION);

        alert.setTitle("No Notebook Selected");
        alert.setHeaderText(null);
        alert.setContentText("Please select a notebook to delete.");

        alert.showAndWait();
    }

    private void deleteNotebook() {

        if (selectedNotebookId == null) {
            showAlert(
            );
            return;
        }

        // Save the currently edited note before deletion
        saveCurrentNote();

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Delete Notebook");
        confirmation.setHeaderText("Delete this notebook?");
        confirmation.setContentText(
                "All notes inside this notebook will also be deleted.\n" +
                        "This action cannot be undone."
        );

        confirmation.showAndWait().ifPresent(response -> {

            if (response == ButtonType.OK) {

                int notebookId = selectedNotebookId;

                saveCurrentNote();

                notebookRepository.softDeleteWithNotes(notebookId);

                selectedNote = null;
                selectedNotebookId = null;

                noteList.getSelectionModel().clearSelection();

                displayNote(null);

                loadNotebooks();
                loadNotes();
            }
        });
    }

    private void searchNotes(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            loadNotes();
            return;
        }

        notes.setAll(noteRepository.search(keyword));
    }
}
