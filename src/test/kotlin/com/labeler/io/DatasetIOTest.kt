package com.labeler.io

import com.labeler.models.DataItem
import com.labeler.models.Dataset
import com.labeler.models.Label
import java.nio.file.Files
import java.nio.file.Path
import java.util.UUID
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DatasetIOTest {

    private fun tempDir(): Path = createTempDirectory("labeler-test")

    private fun cleanup(dir: Path) {
        dir.toFile().deleteRecursively()
    }

    private fun sampleLabels(): List<Label> = listOf(
        Label(id = "pos", name = "Positive", description = "good", shortcut = 'p'),
        Label(id = "neg", name = "Negative", description = "bad", shortcut = 'n')
    )

    private fun sampleDataset(): Dataset = Dataset(
        items = listOf(
            DataItem(id = "i1", text = "hello", labels = listOf("pos")),
            DataItem(
                id = "i2",
                text = "world, with comma",
                labels = listOf("pos", "neg"),
                metadata = mapOf("source" to "unit")
            ),
            DataItem(id = "i3", text = "no labels")
        ),
        labels = sampleLabels(),
        name = "sample"
    )

    @Test
    fun saveJsonAndLoadJsonRoundTrip() {
        val dir = tempDir()
        try {
            val path = dir.resolve("data.json")
            val original = sampleDataset()
            DatasetIO.saveJson(original, path)
            val loaded = DatasetIO.loadJson(path)
            assertEquals(original, loaded, "round trip dataset must match")
            assertEquals(original.labels, loaded.labels, "labels must be restored")
            assertEquals(original.items, loaded.items, "items must be restored")
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun saveJsonCreatesParentDirectories() {
        val dir = tempDir()
        try {
            val deep = dir.resolve("tmp").resolve("a").resolve("b").resolve("c").resolve("data.json")
            assertTrue(!Files.exists(deep.parent), "parent must not exist before save")
            DatasetIO.saveJson(sampleDataset(), deep)
            assertTrue(Files.exists(deep), "file must exist after save")
            assertTrue(Files.exists(deep.parent), "parent dir must be created")
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun importTextLinesSkipsBlankLinesAndTrims() {
        val dir = tempDir()
        try {
            val path = dir.resolve("lines.txt")
            Files.writeString(path, "  first line  \n\n  second line\n")
            val ds = DatasetIO.importTextLines(path, sampleLabels(), "txt-ds")
            assertEquals(2, ds.items.size, "blank line must be skipped")
            assertEquals("first line", ds.items[0].text, "text must be trimmed")
            assertEquals("second line", ds.items[1].text, "text must be trimmed")
            assertEquals("txt-ds", ds.name, "name must be set")
            for (item in ds.items) {
                val parsed = runCatching { UUID.fromString(item.id) }
                assertTrue(parsed.isSuccess, "id must be a valid UUID")
            }
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun importCsvBasicHeaderAndExtraMetadata() {
        val dir = tempDir()
        try {
            val path = dir.resolve("basic.csv")
            Files.writeString(path, "text,extra\nfoo,e1\nbar,e2\n")
            val ds = DatasetIO.importCsv(path, "text", sampleLabels(), "csv-ds")
            assertEquals(2, ds.items.size, "must read 2 rows")
            assertEquals("foo", ds.items[0].text, "first row text")
            assertEquals("bar", ds.items[1].text, "second row text")
            assertEquals("e1", ds.items[0].metadata["extra"], "extra metadata row 0")
            assertEquals("e2", ds.items[1].metadata["extra"], "extra metadata row 1")
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun importCsvUsesIdColumnWhenPresent() {
        val dir = tempDir()
        try {
            val path = dir.resolve("with-id.csv")
            Files.writeString(path, "id,text,extra\nmy-id-1,foo,e1\nmy-id-2,bar,e2\n")
            val ds = DatasetIO.importCsv(path, "text", sampleLabels(), "csv-ds")
            assertEquals(2, ds.items.size, "two rows")
            assertEquals("my-id-1", ds.items[0].id, "id must come from id column")
            assertEquals("my-id-2", ds.items[1].id, "id must come from id column")
            assertEquals(null, ds.items[0].metadata["id"], "id must not be in metadata")
            assertEquals("e1", ds.items[0].metadata["extra"], "extra preserved")
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun importCsvHandlesQuotedCommasAndEscapedQuotes() {
        val dir = tempDir()
        try {
            val path = dir.resolve("quoted.csv")
            Files.writeString(
                path,
                "text,extra\n\"hello, world\",plain\n\"she said \"\"hi\"\"\",x\n"
            )
            val ds = DatasetIO.importCsv(path, "text", sampleLabels(), "csv-q")
            assertEquals(2, ds.items.size, "two quoted rows")
            assertEquals("hello, world", ds.items[0].text, "comma inside quotes preserved")
            assertEquals("plain", ds.items[0].metadata["extra"], "extra parsed")
            assertEquals("she said \"hi\"", ds.items[1].text, "escaped quotes decoded")
            assertEquals("x", ds.items[1].metadata["extra"], "extra after quoted field")
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun exportLabeledCsvRoundTripFormat() {
        val dir = tempDir()
        try {
            val path = dir.resolve("out.csv")
            val ds = Dataset(
                items = listOf(
                    DataItem(id = "id-a", text = "no comma", labels = listOf("pos")),
                    DataItem(
                        id = "id-b",
                        text = "has, comma",
                        labels = listOf("pos", "neg")
                    )
                ),
                labels = sampleLabels(),
                name = "exp"
            )
            DatasetIO.exportLabeledCsv(ds, path)
            val text = Files.readString(path)
            val lines = text.split("\n").filter { it.isNotEmpty() }
            assertEquals("id,text,labels", lines[0], "header line must match")
            assertEquals(3, lines.size, "header plus two rows")

            val rowA = lines[1]
            assertTrue(rowA.startsWith("id-a,"), "row a starts with id")
            assertTrue(rowA.endsWith(",pos"), "row a ends with single label")

            val rowB = lines[2]
            assertTrue(rowB.contains("\"has, comma\""), "comma value must be quoted")
            assertTrue(rowB.contains("pos;neg"), "labels joined with semicolons")
        } finally {
            cleanup(dir)
        }
    }

    @Test
    fun exportLabeledCsvSeparatesMultipleLabelsBySemicolon() {
        val dir = tempDir()
        try {
            val path = dir.resolve("multi.csv")
            val ds = Dataset(
                items = listOf(
                    DataItem(id = "x", text = "t", labels = listOf("a", "b", "c"))
                ),
                labels = listOf(
                    Label(id = "a", name = "A"),
                    Label(id = "b", name = "B"),
                    Label(id = "c", name = "C")
                )
            )
            DatasetIO.exportLabeledCsv(ds, path)
            val text = Files.readString(path)
            assertTrue(text.contains("a;b;c"), "labels joined with semicolons")
            val lines = text.split("\n").filter { it.isNotEmpty() }
            assertEquals("id,text,labels", lines[0], "header line")
        } finally {
            cleanup(dir)
        }
    }
}
