package com.example.notes.web;

import com.example.notes.model.Note;
import com.example.notes.presenter.WebNotePresenter;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;

public class WebNoteServer {
    private final int port;
    private final WebNotePresenter presenter;

    public WebNoteServer(int port, WebNotePresenter presenter) {
        this.port = port;
        this.presenter = presenter;
    }

    public void startAndBlock() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
            server.createContext("/", this::handleIndex);
            server.createContext("/api/notes", this::handleNotes);
            server.createContext("/api/notes/", this::handleNoteById);
            server.setExecutor(null);
            server.start();

            System.out.println("Notes UI running at http://localhost:" + port);
            System.out.println("Press Ctrl+C to stop.");

            CountDownLatch latch = new CountDownLatch(1);
            latch.await();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start HTTP server", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Server interrupted", e);
        }
    }

    private void handleIndex(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            writeText(exchange, 405, "Method Not Allowed", "text/plain");
            return;
        }

        writeText(exchange, 200, html(), "text/html; charset=utf-8");
    }

    private void handleNotes(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();

        if ("GET".equals(method)) {
            List<Note> notes = presenter.listNotes();
            writeJson(exchange, 200, notesToJson(notes));
            return;
        }

        if ("POST".equals(method)) {
            try {
                Map<String, String> form = readFormBody(exchange);
                Note created = presenter.createNote(form.get("title"), form.get("content"));
                writeJson(exchange, 201, noteToJson(created));
            } catch (IllegalArgumentException e) {
                writeJson(exchange, 400, errorJson(e.getMessage()));
            }
            return;
        }

        writeText(exchange, 405, "Method Not Allowed", "text/plain");
    }

    private void handleNoteById(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod().toUpperCase();
        Long id = parseId(exchange.getRequestURI().getPath());
        if (id == null) {
            writeJson(exchange, 400, errorJson("Invalid note id."));
            return;
        }

        try {
            if ("PUT".equals(method)) {
                Map<String, String> form = readFormBody(exchange);
                presenter.updateNote(id, form.get("title"), form.get("content"));
                writeJson(exchange, 200, okJson("Note updated."));
                return;
            }

            if ("DELETE".equals(method)) {
                presenter.deleteNote(id);
                writeJson(exchange, 200, okJson("Note deleted."));
                return;
            }

            writeText(exchange, 405, "Method Not Allowed", "text/plain");
        } catch (IllegalArgumentException e) {
            writeJson(exchange, 404, errorJson(e.getMessage()));
        }
    }

    private static Long parseId(String path) {
        String idPart = path.substring("/api/notes/".length()).trim();
        if (idPart.isEmpty()) {
            return null;
        }

        try {
            return Long.parseLong(idPart);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Map<String, String> readFormBody(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        return parseForm(body);
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> values = new HashMap<>();
        if (body == null || body.isBlank()) {
            return values;
        }

        String[] pairs = body.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            String key = decode(keyValue[0]);
            String value = keyValue.length > 1 ? decode(keyValue[1]) : "";
            values.put(key, value);
        }
        return values;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static void writeJson(HttpExchange exchange, int status, String json) throws IOException {
        writeText(exchange, status, json, "application/json; charset=utf-8");
    }

    private static void writeText(HttpExchange exchange, int status, String text, String contentType) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String noteToJson(Note note) {
        return "{"
                + "\"id\":" + note.getId() + ","
                + "\"title\":\"" + escapeJson(note.getTitle()) + "\","
                + "\"content\":\"" + escapeJson(note.getContent()) + "\","
                + "\"createdAt\":" + note.getCreatedAt() + ","
                + "\"updatedAt\":" + note.getUpdatedAt()
                + "}";
    }

    private static String notesToJson(List<Note> notes) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < notes.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(noteToJson(notes.get(i)));
        }
        sb.append(']');
        return sb.toString();
    }

    private static String okJson(String message) {
        return "{\"message\":\"" + escapeJson(message) + "\"}";
    }

    private static String errorJson(String message) {
        return "{\"error\":\"" + escapeJson(message) + "\"}";
    }

    private static String escapeJson(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    private static String html() {
        return """
<!doctype html>
<html lang=\"en\">
<head>
  <meta charset=\"utf-8\" />
  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1\" />
  <title>Notes MVP</title>
  <style>
    :root {
      --bg: #f6f4ef;
      --panel: #fffdf8;
      --ink: #1f2937;
      --muted: #6b7280;
      --primary: #0f766e;
      --danger: #b91c1c;
      --line: #e5e7eb;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: Georgia, 'Times New Roman', serif;
      color: var(--ink);
      background: radial-gradient(circle at top left, #fffdf8 0%, var(--bg) 65%);
      min-height: 100vh;
    }
    .wrap { max-width: 980px; margin: 32px auto; padding: 0 16px; }
    h1 { font-size: 40px; margin: 0 0 4px; }
    .sub { color: var(--muted); margin: 0 0 24px; }
    .grid { display: grid; grid-template-columns: 1fr; gap: 16px; }
    @media (min-width: 900px) {
      .grid { grid-template-columns: 320px 1fr; }
    }
    .card {
      background: var(--panel);
      border: 1px solid var(--line);
      border-radius: 16px;
      padding: 16px;
      box-shadow: 0 10px 28px rgba(0,0,0,0.06);
    }
    label { display: block; font-weight: 700; margin: 8px 0 4px; }
    input, textarea {
      width: 100%;
      padding: 10px;
      border: 1px solid #d1d5db;
      border-radius: 10px;
      background: #fff;
      font: inherit;
    }
    textarea { min-height: 120px; resize: vertical; }
    .row { display: flex; gap: 8px; flex-wrap: wrap; margin-top: 10px; }
    button {
      border: 0;
      border-radius: 10px;
      padding: 10px 14px;
      font-weight: 700;
      cursor: pointer;
      transition: transform .15s ease;
    }
    button:hover { transform: translateY(-1px); }
    .primary { background: var(--primary); color: #fff; }
    .ghost { background: #e2e8f0; color: #0f172a; }
    .danger { background: var(--danger); color: #fff; }
    .status { min-height: 20px; color: var(--muted); font-size: 14px; margin-top: 8px; }
    .note {
      border: 1px solid var(--line);
      border-radius: 12px;
      padding: 12px;
      margin-bottom: 10px;
      background: #fff;
    }
    .title { font-size: 22px; margin: 0 0 8px; }
    .content { margin: 0 0 8px; white-space: pre-wrap; }
    .meta { color: var(--muted); font-size: 12px; margin-bottom: 10px; }
  </style>
</head>
<body>
  <div class=\"wrap\">
    <h1>Notes MVP</h1>
    <p class=\"sub\">Localhost UI for create, edit, delete, and persistent storage.</p>

    <div class=\"grid\">
      <section class=\"card\">
        <h2 id=\"formTitle\">Create Note</h2>
        <input type=\"hidden\" id=\"noteId\" />

        <label for=\"title\">Title</label>
        <input id=\"title\" placeholder=\"Write a short title\" />

        <label for=\"content\">Content</label>
        <textarea id=\"content\" placeholder=\"Write your note here\"></textarea>

        <div class=\"row\">
          <button class=\"primary\" id=\"saveBtn\">Save</button>
          <button class=\"ghost\" id=\"newBtn\" type=\"button\">New</button>
        </div>
        <div class=\"status\" id=\"status\"></div>
      </section>

      <section class=\"card\">
        <h2>All Notes</h2>
        <div id=\"notes\"></div>
      </section>
    </div>
  </div>

  <script>
    const noteId = document.getElementById('noteId');
    const title = document.getElementById('title');
    const content = document.getElementById('content');
    const saveBtn = document.getElementById('saveBtn');
    const newBtn = document.getElementById('newBtn');
    const notesEl = document.getElementById('notes');
    const statusEl = document.getElementById('status');
    const formTitle = document.getElementById('formTitle');

    function setStatus(message, isError = false) {
      statusEl.textContent = message;
      statusEl.style.color = isError ? '#b91c1c' : '#6b7280';
    }

    function resetForm() {
      noteId.value = '';
      title.value = '';
      content.value = '';
      formTitle.textContent = 'Create Note';
      saveBtn.textContent = 'Save';
      setStatus('');
    }

    function fmt(ms) {
      return new Date(ms).toLocaleString();
    }

    async function loadNotes() {
      const res = await fetch('/api/notes');
      const notes = await res.json();

      if (!notes.length) {
        notesEl.innerHTML = '<p>No notes yet.</p>';
        return;
      }

      notesEl.innerHTML = notes.map(n => `
        <article class=\"note\">
          <h3 class=\"title\">${escapeHtml(n.title)}</h3>
          <p class=\"content\">${escapeHtml(n.content)}</p>
          <p class=\"meta\">Created ${fmt(n.createdAt)} · Updated ${fmt(n.updatedAt)}</p>
          <div class=\"row\">
            <button class=\"ghost\" data-edit=\"${n.id}\">Edit</button>
            <button class=\"danger\" data-delete=\"${n.id}\">Delete</button>
          </div>
        </article>
      `).join('');

      notesEl.querySelectorAll('[data-edit]').forEach(btn => {
        btn.addEventListener('click', () => {
          const n = notes.find(x => String(x.id) === btn.dataset.edit);
          if (!n) return;
          noteId.value = n.id;
          title.value = n.title;
          content.value = n.content;
          formTitle.textContent = 'Edit Note #' + n.id;
          saveBtn.textContent = 'Update';
          setStatus('Editing note #' + n.id);
          window.scrollTo({ top: 0, behavior: 'smooth' });
        });
      });

      notesEl.querySelectorAll('[data-delete]').forEach(btn => {
        btn.addEventListener('click', async () => {
          const id = btn.dataset.delete;
          const ok = confirm('Delete note #' + id + '?');
          if (!ok) return;

          const res = await fetch('/api/notes/' + id, { method: 'DELETE' });
          const payload = await res.json();
          if (!res.ok) {
            setStatus(payload.error || 'Delete failed.', true);
            return;
          }

          setStatus(payload.message || 'Note deleted.');
          if (String(noteId.value) === String(id)) {
            resetForm();
          }
          await loadNotes();
        });
      });
    }

    saveBtn.addEventListener('click', async () => {
      const params = new URLSearchParams();
      params.set('title', title.value);
      params.set('content', content.value);

      let res;
      if (noteId.value) {
        res = await fetch('/api/notes/' + noteId.value, { method: 'PUT', body: params });
      } else {
        res = await fetch('/api/notes', { method: 'POST', body: params });
      }

      const payload = await res.json();
      if (!res.ok) {
        setStatus(payload.error || 'Save failed.', true);
        return;
      }

      setStatus(noteId.value ? 'Note updated.' : 'Note created.');
      resetForm();
      await loadNotes();
    });

    newBtn.addEventListener('click', resetForm);

    function escapeHtml(v) {
      return String(v)
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
    }

    loadNotes().catch(err => {
      setStatus('Failed to load notes: ' + err.message, true);
    });
  </script>
</body>
</html>
""";
    }
}
