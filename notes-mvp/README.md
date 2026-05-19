# Java MVP Notes Application

A simple Notes app built with the MVP (Model-View-Presenter) pattern.

## Features

- Create notes
- Store notes in a local file (`data/notes.db`)
- List notes
- Edit notes
- Delete notes
- Browser UI on localhost

## Project Structure

- `src/main/java/com/example/notes/model` - Data model and storage
- `src/main/java/com/example/notes/view` - Console UI
- `src/main/java/com/example/notes/presenter` - App logic
- `src/main/java/com/example/notes/web` - HTTP server and web UI
- `src/main/java/com/example/notes/Main.java` - Entry point

## Compile

From the `notes-mvp` folder:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -d out src/main/java/com/example/notes/Main.java src/main/java/com/example/notes/model/*.java src/main/java/com/example/notes/view/*.java src/main/java/com/example/notes/presenter/*.java src/main/java/com/example/notes/web/*.java
```

## Maven Build

From the `notes-mvp` folder:

```powershell
mvn clean compile
```

## Run

```powershell
java -cp out com.example.notes.Main
```

Then open:

```text
http://localhost:8080
```

## Optional Console Mode

```powershell
java -cp out com.example.notes.Main --console
```

## Maven Run

```powershell
mvn exec:java
```
