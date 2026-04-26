# data-labeler

A small, dependency-light interactive data labeling tool written in Kotlin.

Built for quickly labeling text datasets from the terminal: import plain text, CSV, or JSON Lines, label items interactively with single-key shortcuts, and export the result as JSON, JSONL, or CSV.

## Features

- **Interactive CLI labeling** with single-character shortcuts, multi-label support, undo, back, skip, and auto-save every 5 items.
- **Multiple input formats**: plain text (one item per line), CSV (with header and quoted fields), and JSON Lines.
- **Multiple output formats**: pretty JSON (canonical dataset), JSONL (one item per line), and CSV (id, text, labels).
- **Statistics view**: progress and per-label counts.
- **Pure Kotlin**, no GUI deps. Only dependency is `kotlinx-serialization-json`.

## Project layout

```
src/main/kotlin/com/labeler/
  Main.kt                  CLI entry point
  models/                  DataItem, Label, Dataset (@Serializable)
  io/DatasetIO.kt          JSON / JSONL / CSV / text I/O
  cli/LabelingSession.kt   Interactive labeling loop
src/test/kotlin/com/labeler/
  models/                  21 unit tests
  io/                      8 unit tests
samples/
  sample_data.txt          10-line sentiment-style sample
  sample_labels.json       Three labels with shortcuts
```

## Requirements

- JDK 17+
- Gradle (or use the wrapper once generated on a JDK-17 machine)

## Build & run

```bash
gradle build
gradle run --args="<subcommand> <args...>"
```

Or run a packaged distribution:

```bash
gradle installDist
./build/install/data-labeler/bin/data-labeler <subcommand> <args...>
```

## Commands

```
labeler import-text  <input.txt>   <labels.json> <output.json>
labeler import-csv   <input.csv>   <labels.json> <output.json> [textColumn]
labeler import-jsonl <input.jsonl> <labels.json> <output.json>
labeler label        <dataset.json>
labeler export       <dataset.json> <output.csv>
labeler export-jsonl <dataset.json> <output.jsonl>
labeler stats        <dataset.json>
```

### Labels file

A JSON array of label definitions. The optional `shortcut` is a single character used as a hotkey during the interactive session.

```json
[
  {"id":"pos","name":"Positive","description":"Positive sentiment","shortcut":"p"},
  {"id":"neg","name":"Negative","description":"Negative sentiment","shortcut":"n"},
  {"id":"neu","name":"Neutral","description":"Neutral sentiment","shortcut":"u"}
]
```

## Quick start

```bash
# 1. Import sample text into a dataset
gradle run --args="import-text samples/sample_data.txt samples/sample_labels.json data.json"

# 2. Label interactively
gradle run --args="label data.json"

# 3. See progress
gradle run --args="stats data.json"

# 4. Export labeled rows as CSV
gradle run --args="export data.json data.csv"
```

## Interactive session keys

| Key                     | Action                                              |
| ----------------------- | --------------------------------------------------- |
| label shortcut (e.g. `p`) | Apply that label and advance                      |
| label id or `id1,id2`   | Apply one or more labels (comma/space separated)    |
| `s` / `skip`            | Skip current item                                   |
| `b` / `back`            | Move pointer back to previous item                  |
| `u` / `undo`            | Clear labels on the previous item                   |
| `l` / `labels`          | Re-print the label list                             |
| `stats`                 | Show progress and per-label counts                  |
| `save`                  | Save dataset to disk                                |
| `?` / `help`            | Show help                                           |
| `q` / `quit`            | Save and exit                                       |

The session also auto-saves every 5 labeled items.

## Data model

```kotlin
data class Label(val id: String, val name: String, val description: String = "", val shortcut: Char? = null)
data class DataItem(val id: String, val text: String, val labels: List<String> = emptyList(), val metadata: Map<String, String> = emptyMap())
data class Dataset(val items: List<DataItem>, val labels: List<Label>, val name: String = "dataset")
```

`DataItem.labels` is a list, so multi-label datasets are supported out of the box.

## Tests

```bash
gradle test
```

29 unit tests cover the model invariants and the I/O round-trips (JSON save/load, CSV quoting and escape, id-column handling, UUID generation, multi-label statistics).

## License

MIT
