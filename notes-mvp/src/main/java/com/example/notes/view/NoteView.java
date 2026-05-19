package com.example.notes.view;

import com.example.notes.model.Note;
import com.example.notes.presenter.NotePresenter;

import java.util.List;

public interface NoteView {
    void start(NotePresenter presenter);

    void showNotes(List<Note> notes);

    void showMessage(String message);
}
