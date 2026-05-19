package com.example.notes.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class NoteRepository {
    private final Path storageFile;
    private final Map<Long, Note> notesById;
    private long nextId;

    public NoteRepository(Path storageFile) {
        this.storageFile = storageFile;
        this.notesById = new LinkedHashMap<>();
        this.nextId = 1;
        loadFromFile();
    }

    public synchronized Note createNote(String title, String content) {
        long now = System.currentTimeMillis();
        Note note = new Note(nextId++, title, content, now, now);
        notesById.put(note.getId(), note);
        saveToFile();
        return note;
    }

    public synchronized List<Note> getAllNotes() {
        List<Note> notes = new ArrayList<>(notesById.values());
        notes.sort(Comparator.comparingLong(Note::getUpdatedAt).reversed());
        return notes;
    }

    public synchronized Note findById(long id) {
        return notesById.get(id);
    }

    public synchronized boolean updateNote(long id, String title, String content) {
        Note existing = notesById.get(id);
        if (existing == null) {
            return false;
        }

        existing.setTitle(title);
        existing.setContent(content);
        existing.setUpdatedAt(System.currentTimeMillis());
        saveToFile();
        return true;
    }

    public synchronized boolean deleteNote(long id) {
        Note removed = notesById.remove(id);
        if (removed == null) {
            return false;
        }

        saveToFile();
        return true;
    }

    private void loadFromFile() {
        try {
            Path parent = storageFile.getParent();
            if (parent != null && Files.notExists(parent)) {
                Files.createDirectories(parent);
            }

            if (Files.notExists(storageFile)) {
                Files.createFile(storageFile);
                return;
            }

            List<String> lines = Files.readAllLines(storageFile, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.isBlank()) {
                    continue;
                }

                String[] parts = line.split("\\|", 5);
                if (parts.length != 5) {
                    continue;
                }

                long id = Long.parseLong(parts[0]);
                long createdAt = Long.parseLong(parts[1]);
                long updatedAt = Long.parseLong(parts[2]);
                String title = decode(parts[3]);
                String content = decode(parts[4]);

                notesById.put(id, new Note(id, title, content, createdAt, updatedAt));
                nextId = Math.max(nextId, id + 1);
            }
        } catch (IOException | NumberFormatException e) {
            throw new IllegalStateException("Failed to load notes from storage", e);
        }
    }

    private void saveToFile() {
        List<String> lines = new ArrayList<>();
        for (Note note : notesById.values()) {
            String serialized = String.join("|",
                    String.valueOf(note.getId()),
                    String.valueOf(note.getCreatedAt()),
                    String.valueOf(note.getUpdatedAt()),
                    encode(note.getTitle()),
                    encode(note.getContent()));
            lines.add(serialized);
        }

        try {
            Files.write(storageFile, lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to save notes to storage", e);
        }
    }

    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
    }
}
