package com.example.notes.view;

import com.example.notes.model.Note;
import com.example.notes.presenter.NotePresenter;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

public class ConsoleNoteView implements NoteView {
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    @Override
    public void start(NotePresenter presenter) {
        Scanner scanner = new Scanner(System.in);

        while (true) {
            printMenu();
            String input = scanner.nextLine().trim();

            switch (input) {
                case "1":
                    handleCreate(scanner, presenter);
                    break;
                case "2":
                    presenter.onListRequested();
                    break;
                case "3":
                    handleEdit(scanner, presenter);
                    break;
                case "4":
                    handleDelete(scanner, presenter);
                    break;
                case "5":
                    showMessage("Goodbye!");
                    return;
                default:
                    showMessage("Invalid option.");
            }
        }
    }

    @Override
    public void showNotes(List<Note> notes) {
        if (notes.isEmpty()) {
            showMessage("No notes found.");
            return;
        }

        for (Note note : notes) {
            System.out.println("----------------------------------------");
            System.out.println("ID: " + note.getId());
            System.out.println("Title: " + note.getTitle());
            System.out.println("Content: " + note.getContent());
            System.out.println("Created: " + FORMATTER.format(Instant.ofEpochMilli(note.getCreatedAt())));
            System.out.println("Updated: " + FORMATTER.format(Instant.ofEpochMilli(note.getUpdatedAt())));
        }
        System.out.println("----------------------------------------");
    }

    @Override
    public void showMessage(String message) {
        System.out.println(message);
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== Notes App (MVP) ===");
        System.out.println("1. Create note");
        System.out.println("2. List notes");
        System.out.println("3. Edit note");
        System.out.println("4. Delete note");
        System.out.println("5. Exit");
        System.out.print("Choose option: ");
    }

    private void handleCreate(Scanner scanner, NotePresenter presenter) {
        System.out.print("Title: ");
        String title = scanner.nextLine();
        System.out.print("Content: ");
        String content = scanner.nextLine();
        presenter.onCreateRequested(title, content);
    }

    private void handleEdit(Scanner scanner, NotePresenter presenter) {
        Long id = readId(scanner, "Note id to edit: ");
        if (id == null) {
            showMessage("Invalid id.");
            return;
        }

        System.out.print("New title (blank keeps current): ");
        String title = scanner.nextLine();
        System.out.print("New content (blank keeps current): ");
        String content = scanner.nextLine();
        presenter.onEditRequested(id, title, content);
    }

    private void handleDelete(Scanner scanner, NotePresenter presenter) {
        Long id = readId(scanner, "Note id to delete: ");
        if (id == null) {
            showMessage("Invalid id.");
            return;
        }

        presenter.onDeleteRequested(id);
    }

    private Long readId(Scanner scanner, String prompt) {
        System.out.print(prompt);
        String raw = scanner.nextLine().trim();
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
