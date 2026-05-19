package com.example.notes.presenter;

import com.example.notes.model.Note;
import com.example.notes.model.NoteRepository;

import java.util.List;

public class WebNotePresenter {
    private final NoteRepository repository;

    public WebNotePresenter(NoteRepository repository) {
        this.repository = repository;
    }

    public List<Note> listNotes() {
        return repository.getAllNotes();
    }

    public Note createNote(String title, String content) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required.");
        }
        return repository.createNote(title.trim(), content == null ? "" : content.trim());
    }

    public void updateNote(long id, String title, String content) {
        Note existing = repository.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Note not found.");
        }

        String titleToSave = (title == null || title.isBlank()) ? existing.getTitle() : title.trim();
        String contentToSave = (content == null || content.isBlank()) ? existing.getContent() : content.trim();

        repository.updateNote(id, titleToSave, contentToSave);
    }

    public void deleteNote(long id) {
        boolean deleted = repository.deleteNote(id);
        if (!deleted) {
            throw new IllegalArgumentException("Note not found.");
        }
    }
}
