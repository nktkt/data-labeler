package com.labeler.cli

import com.labeler.io.DatasetIO
import com.labeler.models.Dataset
import com.labeler.models.DataItem
import com.labeler.models.Label
import java.nio.file.Path

/** Interactive CLI session for labeling items in a [Dataset]. */
class LabelingSession(initialDataset: Dataset, private val savePath: Path) {

    private var current: Dataset = initialDataset
    private val history = ArrayDeque<String>()
    private val skipped = mutableSetOf<String>()
    private var sinceLastSave: Int = 0

    fun run() {
        printProgress()
        printLabels()

        loop@ while (true) {
            val item = nextItem()
            if (item == null) {
                println("All items labeled. Saving and exiting.")
                save()
                return
            }

            printItem(item)
            print("> ")
            val raw = readLine() ?: run {
                println("EOF detected. Saving and exiting.")
                save()
                return
            }
            val input = raw.trim()
            if (input.isEmpty()) {
                println("Unknown command. Type ? for help.")
                continue@loop
            }

            when (input.lowercase()) {
                "s", "skip" -> {
                    skipped.add(item.id)
                    continue@loop
                }
                "b", "back" -> {
                    val prev = history.removeLastOrNull()
                    if (prev == null) {
                        println("No previous item.")
                    } else {
                        skipped.remove(prev)
                    }
                    continue@loop
                }
                "u", "undo" -> {
                    val prev = history.lastOrNull()
                    if (prev == null) {
                        println("No previous item to undo.")
                    } else {
                        val target = current.items.firstOrNull { it.id == prev }
                        if (target != null) {
                            val cleared = target.copy(labels = emptyList())
                            current = current.updateItem(cleared)
                            history.removeLast()
                            println("Cleared labels on ${prev.take(8)}.")
                        }
                    }
                    continue@loop
                }
                "?", "help" -> {
                    printHelp()
                    continue@loop
                }
                "l", "labels" -> {
                    printLabels()
                    continue@loop
                }
                "stats" -> {
                    printStats()
                    continue@loop
                }
                "save" -> {
                    save()
                    continue@loop
                }
                "q", "quit" -> {
                    save()
                    println("Goodbye.")
                    return
                }
            }

            val labelIds = resolveLabels(input)
            if (labelIds == null) {
                println("Unknown command. Type ? for help.")
                continue@loop
            }

            var updated: DataItem = item
            for (id in labelIds) {
                updated = updated.withLabel(id)
            }
            current = current.updateItem(updated)
            history.addLast(item.id)
            skipped.remove(item.id)

            sinceLastSave++
            if (sinceLastSave >= 5) {
                save()
                println("Auto-saved")
                sinceLastSave = 0
            }
        }
    }

    private fun nextItem(): DataItem? {
        return current.items.firstOrNull { !it.isLabeled() && it.id !in skipped }
    }

    private fun resolveLabels(input: String): List<String>? {
        if (input.length == 1) {
            val ch = input[0]
            val byShortcut = current.labels.firstOrNull { it.shortcut == ch }
            if (byShortcut != null) return listOf(byShortcut.id)
        }

        val tokens = input.split(',', ' ')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (tokens.isEmpty()) return null

        val resolved = mutableListOf<String>()
        for (t in tokens) {
            val byId = current.labelById(t)
            if (byId != null) {
                resolved.add(byId.id)
                continue
            }
            if (t.length == 1) {
                val byShort = current.labels.firstOrNull { it.shortcut == t[0] }
                if (byShort != null) {
                    resolved.add(byShort.id)
                    continue
                }
            }
            return null
        }
        return resolved
    }

    private fun save() {
        DatasetIO.saveJson(current, savePath)
    }

    private fun printProgress() {
        val labeled = current.labeledCount()
        val total = current.items.size
        val pct = (current.progress() * 100).toInt()
        println("Progress: $labeled/$total ($pct%)")
    }

    private fun printLabels() {
        println("Labels:")
        val maxId = current.labels.maxOfOrNull { it.id.length } ?: 0
        for (lbl in current.labels) {
            val sc = lbl.shortcut?.toString() ?: " "
            val idPad = lbl.id.padEnd(maxId)
            val desc = if (lbl.description.isNotEmpty()) " - ${lbl.description}" else ""
            println("  [$sc] $idPad$desc")
        }
    }

    private fun printItem(item: DataItem) {
        val shortId = item.id.take(8)
        println()
        println("[$shortId]")
        if (item.text.length <= 80) {
            println(item.text)
        } else {
            val chunks = item.text.chunked(80)
            println(chunks.first())
            for (c in chunks.drop(1)) {
                println("    $c")
            }
        }
    }

    private fun printHelp() {
        println("Commands:")
        println("  <shortcut>       assign label by shortcut")
        println("  <label-id>       assign label by id")
        println("  a b / a,b        assign multiple labels")
        println("  s | skip         skip this item")
        println("  b | back         go back to previous labeled item")
        println("  u | undo         clear labels on previous item")
        println("  l | labels       show label list")
        println("  stats            show label statistics")
        println("  save             save dataset")
        println("  q | quit         save and quit")
        println("  ? | help         show this help")
    }

    private fun printStats() {
        val stats = current.statistics()
        println("Statistics:")
        if (stats.isEmpty()) {
            println("  (no labels assigned)")
            return
        }
        for ((k, v) in stats) {
            println("  $k: $v")
        }
        printProgress()
    }
}
