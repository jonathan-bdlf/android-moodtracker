package fr.moodtracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** English (default) and French must offer the same strings with the same placeholders. */
class StringsParityTest {
    private data class Entry(val placeholders: List<String>, val translatable: Boolean)

    private val placeholder = Regex("%(\\d+\\$)?[sd]")

    private fun read(path: String): Map<String, Entry> {
        val file = File(path)
        assertTrue("missing $path (run from the app module)", file.exists())
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val result = mutableMapOf<String, Entry>()
        for (tag in listOf("string", "plurals")) {
            val nodes = doc.getElementsByTagName(tag)
            for (i in 0 until nodes.length) {
                val element = nodes.item(i) as Element
                val text = element.textContent
                result[element.getAttribute("name")] = Entry(
                    placeholders = placeholder.findAll(text).map { it.value }.distinct().sorted().toList(),
                    translatable = element.getAttribute("translatable") != "false",
                )
            }
        }
        return result
    }

    private val english = read("src/main/res/values/strings.xml")
    private val french = read("src/main/res/values-fr/strings.xml")

    @Test
    fun `French translates every translatable English string and nothing else`() {
        val translatable = english.filterValues { it.translatable }.keys
        assertEquals(translatable.sorted(), french.keys.sorted())
    }

    @Test
    fun `placeholders are the same in both languages`() {
        french.forEach { (name, entry) ->
            assertEquals("placeholders of $name", english.getValue(name).placeholders, entry.placeholders)
        }
    }
}
