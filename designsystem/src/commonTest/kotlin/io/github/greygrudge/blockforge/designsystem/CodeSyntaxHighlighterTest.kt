package io.github.greygrudge.blockforge.designsystem

import io.github.greygrudge.blockforge.designsystem.components.CodeSyntaxHighlighter
import io.github.greygrudge.blockforge.designsystem.theme.BlockForgePalette
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CodeSyntaxHighlighterTest {

    @Test
    fun languageLabelsMapSupportedExtensions() {
        assertEquals("YAML", CodeSyntaxHighlighter.languageLabel("yml"))
        assertEquals("YAML", CodeSyntaxHighlighter.languageLabel("YAML"))
        assertEquals("JSON", CodeSyntaxHighlighter.languageLabel("json"))
        assertEquals("JSON", CodeSyntaxHighlighter.languageLabel("mcmeta"))
        assertEquals("PROPERTIES", CodeSyntaxHighlighter.languageLabel("properties"))
        assertEquals("TOML", CodeSyntaxHighlighter.languageLabel("toml"))
        assertEquals("TEXT", CodeSyntaxHighlighter.languageLabel("txt"))
    }

    @Test
    fun highlightsYamlJsonPropertiesAndTomlWithoutAlteringText() {
        val yaml = "# comment\nport: 25565\nenabled: true\n"
        val yamlRes = CodeSyntaxHighlighter.highlight(yaml, "yml")
        assertEquals(yaml, yamlRes.text)
        assertTrue(yamlRes.spanStyles.any { it.item.color == BlockForgePalette.SyntaxKey })
        assertTrue(yamlRes.spanStyles.any { it.item.color == BlockForgePalette.SyntaxNumberBool })
        assertTrue(yamlRes.spanStyles.any { it.item.color == BlockForgePalette.SyntaxComment })

        val json = """{"name": "BlockForge", "port": 25565, "ok": true}"""
        val jsonRes = CodeSyntaxHighlighter.highlight(json, "json")
        assertEquals(json, jsonRes.text)
        assertTrue(jsonRes.spanStyles.any { it.item.color == BlockForgePalette.SyntaxKey })
        assertTrue(jsonRes.spanStyles.any { it.item.color == BlockForgePalette.SyntaxString })

        val props = "motd=Welcome\nonline-mode=true"
        assertTrue(CodeSyntaxHighlighter.highlight(props, "properties").spanStyles.isNotEmpty())

        val toml = "[servers]\nlobby = \"127.0.0.1:25566\""
        assertTrue(CodeSyntaxHighlighter.highlight(toml, "toml").spanStyles.any { it.item.color == BlockForgePalette.SyntaxHeader })
    }

    @Test
    fun findAndReplaceHelpersWorkCaseInsensitively() {
        val text = "port=25565\nquery.port=25565\n"
        assertTrue(CodeSyntaxHighlighter.findMatches(text, "   ").isEmpty())

        val matches = CodeSyntaxHighlighter.findMatches(text, "PORT")
        assertEquals(listOf(0..3, 17..20), matches)

        val highlighted = CodeSyntaxHighlighter.highlightWithSearch(text, "properties", "port", currentMatchIndex = 1)
        assertTrue(highlighted.spanStyles.any { it.item.background == BlockForgePalette.SyntaxMatchBg })
        assertTrue(highlighted.spanStyles.any { it.item.background == BlockForgePalette.SyntaxMatchActiveBg })

        val singleReplaced = CodeSyntaxHighlighter.replaceMatch(text, matches.first(), "server-port")
        assertTrue(singleReplaced.startsWith("server-port=25565"))

        val (allReplaced, count) = CodeSyntaxHighlighter.replaceAll(text, "25565", "25570")
        assertEquals(2, count)
        assertEquals("port=25570\nquery.port=25570\n", allReplaced)
    }
}
