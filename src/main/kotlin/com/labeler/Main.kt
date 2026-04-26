package com.labeler

import com.labeler.cli.LabelingSession
import com.labeler.io.DatasetIO
import com.labeler.models.Label
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.ListSerializer
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.readText
import kotlin.system.exitProcess

private val json = Json { ignoreUnknownKeys = true }

private fun usage(): Nothing {
    System.err.println(
        """
        Usage:
          labeler import-text <input.txt> <labels.json> <output.json>
          labeler import-csv <input.csv> <labels.json> <output.json> [textColumn]
          labeler import-jsonl <input.jsonl> <labels.json> <output.json>
          labeler label <dataset.json>
          labeler export <dataset.json> <output.csv>
          labeler export-jsonl <dataset.json> <output.jsonl>
          labeler stats <dataset.json>
        """.trimIndent()
    )
    exitProcess(1)
}

private fun loadLabels(path: Path): List<Label> {
    val text = path.readText()
    return json.decodeFromString(ListSerializer(Label.serializer()), text)
}

fun main(args: Array<String>) {
    if (args.isEmpty()) usage()
    try {
        when (args[0]) {
            "import-text" -> {
                if (args.size < 4) usage()
                val labels = loadLabels(Path(args[2]))
                val ds = DatasetIO.importTextLines(Path(args[1]), labels)
                DatasetIO.saveJson(ds, Path(args[3]))
                println("Imported ${ds.items.size} items -> ${args[3]}")
            }
            "import-csv" -> {
                if (args.size < 4) usage()
                val labels = loadLabels(Path(args[2]))
                val textColumn = if (args.size >= 5) args[4] else "text"
                val ds = DatasetIO.importCsv(Path(args[1]), textColumn, labels)
                DatasetIO.saveJson(ds, Path(args[3]))
                println("Imported ${ds.items.size} items -> ${args[3]}")
            }
            "import-jsonl" -> {
                if (args.size < 4) usage()
                val labels = loadLabels(Path(args[2]))
                val ds = DatasetIO.importJsonl(Path(args[1]), labels)
                DatasetIO.saveJson(ds, Path(args[3]))
                println("Imported ${ds.items.size} items -> ${args[3]}")
            }
            "export-jsonl" -> {
                if (args.size < 3) usage()
                val ds = DatasetIO.loadJson(Path(args[1]))
                DatasetIO.exportJsonl(ds, Path(args[2]))
                println("Exported -> ${args[2]}")
            }
            "label" -> {
                if (args.size < 2) usage()
                val path = Path(args[1])
                val ds = DatasetIO.loadJson(path)
                LabelingSession(ds, path).run()
            }
            "export" -> {
                if (args.size < 3) usage()
                val ds = DatasetIO.loadJson(Path(args[1]))
                DatasetIO.exportLabeledCsv(ds, Path(args[2]))
                println("Exported -> ${args[2]}")
            }
            "stats" -> {
                if (args.size < 2) usage()
                val ds = DatasetIO.loadJson(Path(args[1]))
                val total = ds.items.size
                val labeled = ds.labeledCount()
                println("Dataset: ${ds.name}")
                println("Total: $total")
                println("Labeled: $labeled")
                println("Unlabeled: ${total - labeled}")
                println("Progress: ${(ds.progress() * 100).toInt()}%")
                println()
                println("By label:")
                val nameById = ds.labels.associate { it.id to it.name }
                val counts = ds.statistics()
                if (counts.values.all { it == 0 }) {
                    println("  (none)")
                } else {
                    for ((id, c) in counts.entries.sortedByDescending { it.value }) {
                        val name = nameById[id] ?: id
                        println("  $name ($id): $c")
                    }
                }
            }
            else -> usage()
        }
    } catch (e: Exception) {
        System.err.println("Error: ${e.message}")
        exitProcess(1)
    }
}
