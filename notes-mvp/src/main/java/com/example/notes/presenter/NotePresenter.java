package com.example.notes.presenter;

import com.example.notes.model.Note;
import com.example.notes.model.NoteRepository;
import com.example.notes.view.NoteView;

import java.util.List;

public class NotePresenter {
    private final NoteView view;
    private final NoteRepository repository;

    public NotePresenter(NoteView view, NoteRepository repository) {
        this.view = view;
        this.repository = repository;
    }

    public void onCreateRequested(String title, String content) {
        if (title == null || title.isBlank()) {
            view.showMessage("Title is required.");
            return;
        }

        Note created = repository.createNote(title.trim(), content == null ? "" : content.trim());
        view.showMessage("Note created with id: " + created.getId());
    }

    public void onListRequested() {
        List<Note> notes = repository.getAllNotes();
        view.showNotes(notes);
    }

    public void onEditRequested(long id, String newTitle, String newContent) {
        Note existing = repository.findById(id);
        if (existing == null) {
            view.showMessage("Note not found.");
            return;
        }

        String titleToSave = (newTitle == null || newTitle.isBlank())
                ? existing.getTitle()
                : newTitle.trim();

        String contentToSave = (newContent == null || newContent.isBlank())
                ? existing.getContent()
                : newContent.trim();

        repository.updateNote(id, titleToSave, contentToSave);
        view.showMessage("Note updated.");
    }

    public void onDeleteRequested(long id) {
        boolean deleted = repository.deleteNote(id);
        if (!deleted) {
            view.showMessage("Note not found.");
            return;
        }

        view.showMessage("Note deleted.");
    }
}
