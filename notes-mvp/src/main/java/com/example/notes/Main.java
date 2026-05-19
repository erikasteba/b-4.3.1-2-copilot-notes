package com.example.notes;

import com.example.notes.model.NoteRepository;
import com.example.notes.presenter.NotePresenter;
import com.example.notes.presenter.WebNotePresenter;
import com.example.notes.view.ConsoleNoteView;
import com.example.notes.web.WebNoteServer;

import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        Path storagePath = Path.of("data", "notes.db");

        NoteRepository repository = new NoteRepository(storagePath);
        boolean consoleMode = args.length > 0 && "--console".equalsIgnoreCase(args[0]);

        if (consoleMode) {
            ConsoleNoteView view = new ConsoleNoteView();
            NotePresenter presenter = new NotePresenter(view, repository);
            view.start(presenter);
            return;
        }

        WebNotePresenter webPresenter = new WebNotePresenter(repository);
        WebNoteServer server = new WebNoteServer(8080, webPresenter);
        server.startAndBlock();
    }
}
