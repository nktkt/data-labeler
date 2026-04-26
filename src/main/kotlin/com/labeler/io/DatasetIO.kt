package com.labeler.io

import com.labeler.models.DataItem
import com.labeler.models.Dataset
import com.labeler.models.Label
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID

object DatasetIO {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val compactJson = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    fun saveJson(dataset: Dataset, path: Path) {
        path.parent?.let {
            if (!Files.exists(it)) Files.createDirectories(it)
        }
        Files.writeString(path, json.encodeToString(dataset))
    }

    fun loadJson(path: Path): Dataset {
        val text = Files.readString(path)
        return json.decodeFromString(Dataset.serializer(), text)
    }

    fun importJsonl(
        path: Path,
        labels: List<Label>,
        datasetName: String = path.fileName.toString()
    ): Dataset {
        val items = Files.readAllLines(path)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                val element = json.parseToJsonElement(line).jsonObject
                val idElement = element["id"]
                val hasId = idElement != null &&
                    idElement is JsonPrimitive &&
                    idElement.jsonPrimitive.content.isNotEmpty()
                val obj = if (hasId) {
                    element
                } else {
                    val map = element.toMutableMap()
                    map["id"] = JsonPrimitive(UUID.randomUUID().toString())
                    JsonObject(map)
                }
                json.decodeFromJsonElement(DataItem.serializer(), obj)
            }
        return Dataset(items = items, labels = labels, name = datasetName)
    }

    fun exportJsonl(dataset: Dataset, path: Path) {
        path.parent?.let {
            if (!Files.exists(it)) Files.createDirectories(it)
        }
        val sb = StringBuilder()
        for (item in dataset.items) {
            sb.append(compactJson.encodeToString(DataItem.serializer(), item))
            sb.append('\n')
        }
        Files.writeString(path, sb.toString())
    }

    fun importTextLines(
        path: Path,
        labels: List<Label>,
        datasetName: String = path.fileName.toString()
    ): Dataset {
        val items = Files.readAllLines(path)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                DataItem(
                    id = UUID.randomUUID().toString(),
                    text = line
                )
            }
        return Dataset(items = items, labels = labels, name = datasetName)
    }

    fun importCsv(
        path: Path,
        textColumn: String = "text",
        labels: List<Label>,
        datasetName: String = path.fileName.toString()
    ): Dataset {
        val rows = parseCsv(Files.readString(path))
        if (rows.isEmpty()) {
            return Dataset(items = emptyList(), labels = labels, name = datasetName)
        }
        val header = rows.first()
        val textIdx = header.indexOf(textColumn)
        val idIdx = header.indexOf("id")

        val items = rows.drop(1).map { row ->
            val text = if (textIdx >= 0 && textIdx < row.size) row[textIdx] else ""
            val id = if (idIdx >= 0 && idIdx < row.size && row[idIdx].isNotEmpty()) {
                row[idIdx]
            } else {
                UUID.randomUUID().toString()
            }
            val metadata = mutableMapOf<String, String>()
            for (i in header.indices) {
                if (i == textIdx || i == idIdx) continue
                val value = if (i < row.size) row[i] else ""
                metadata[header[i]] = value
            }
            DataItem(id = id, text = text, metadata = metadata)
        }
        return Dataset(items = items, labels = labels, name = datasetName)
    }

    fun exportLabeledCsv(dataset: Dataset, path: Path) {
        path.parent?.let {
            if (!Files.exists(it)) Files.createDirectories(it)
        }
        val sb = StringBuilder()
        sb.append("id,text,labels\n")
        for (item in dataset.items) {
            sb.append(escapeCsv(item.id))
            sb.append(',')
            sb.append(escapeCsv(item.text))
            sb.append(',')
            sb.append(escapeCsv(item.labels.joinToString(";")))
            sb.append('\n')
        }
        Files.writeString(path, sb.toString())
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuote) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    private fun parseCsv(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var current = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                        i++
                        continue
                    }
                } else {
                    field.append(c)
                    i++
                    continue
                }
            } else {
                when (c) {
                    '"' -> {
                        inQuotes = true
                        i++
                    }
                    ',' -> {
                        current.add(field.toString())
                        field.clear()
                        i++
                    }
                    '\r' -> {
                        i++
                    }
                    '\n' -> {
                        current.add(field.toString())
                        field.clear()
                        rows.add(current)
                        current = mutableListOf()
                        i++
                    }
                    else -> {
                        field.append(c)
                        i++
                    }
                }
            }
        }
        if (field.isNotEmpty() || current.isNotEmpty()) {
            current.add(field.toString())
            rows.add(current)
        }
        return rows
    }
}
