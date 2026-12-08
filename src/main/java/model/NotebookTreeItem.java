package model;

import javafx.scene.control.TreeItem;

public class NotebookTreeItem extends TreeItem<String> {

    private final Integer notebookId;

    public NotebookTreeItem(String name, Integer notebookId) {
        super(name);
        this.notebookId = notebookId;
    }

    public Integer getNotebookId() {
        return notebookId;
    }
}