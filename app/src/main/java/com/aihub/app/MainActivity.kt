package com.aihub.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF080808)
private val Panel = Color(0xFF171717)
private val Yellow = Color(0xFFFFE500)
private val Muted = Color(0xFFAAAAAA)

// Native plugin contract: plugins are trusted Kotlin features bundled with this app.
// Do not load arbitrary APK/DEX/JAR code from the internet.
private interface NativePlugin {
    val id: String
    val name: String
    val category: String
    val description: String
    val icon: String
}

private data class BuiltInPlugin(
    override val id: String,
    override val name: String,
    override val category: String,
    override val description: String,
    override val icon: String
) : NativePlugin

private object PluginRegistry {
    val plugins: List<NativePlugin> = listOf(
        BuiltInPlugin("prompt_studio", "Prompt Studio", "Productivity", "Create structured prompts for writing, research and business tasks.", "✦"),
        BuiltInPlugin("business_planner", "Business Planner", "Business", "Build a starter business plan outline from your idea.", "▣"),
        BuiltInPlugin("text_toolkit", "Text Toolkit", "Writing", "Count words and characters, change case and clean text.", "Aa"),
        BuiltInPlugin("idea_spark", "Idea Spark", "Creativity", "Explore starter ideas for small businesses and content.", "✧")
    )
}

private data class AiTool(val name: String, val category: String, val description: String, val url: String, val mark: String)
private val tools = listOf(
    AiTool("ChatGPT", "Assistant", "Strategy, research, brainstorming and everyday AI assistance.", "https://chatgpt.com", "✳"),
    AiTool("Claude", "Writing", "Writing, analysis, reasoning and business documents.", "https://claude.ai", "✺"),
    AiTool("Gemini", "Assistant", "Research, writing and Google Workspace productivity.", "https://gemini.google.com", "✦"),
    AiTool("Canva AI", "Design", "Graphics, branding, presentations and marketing content.", "https://www.canva.com", "C"),
    AiTool("Napkin AI", "Design", "Turn written ideas into visual diagrams.", "https://www.napkin.ai", "▰"),
    AiTool("Motion", "Productivity", "AI scheduling, tasks and workload planning.", "https://www.usemotion.com", "〰"),
    AiTool("Gamma", "Presentation", "Create pitch decks, proposals and presentations.", "https://gamma.app", "G"),
    AiTool("Clay", "Business", "Lead research, enrichment and outbound sales workflows.", "https://www.clay.com", "◉"),
    AiTool("Notion AI", "Productivity", "SOPs, documentation and company knowledge.", "https://www.notion.so/product/ai", "N"),
    AiTool("Lindy", "Automation", "AI agents for email, meetings and operations.", "https://www.lindy.ai", "◇"),
    AiTool("Perplexity", "Research", "AI-powered search with cited sources.", "https://www.perplexity.ai", "P"),
    AiTool("DeepL", "Writing", "AI translation and writing assistance.", "https://www.deepl.com", "D"),
    AiTool("Midjourney", "Image", "Generate creative images from text prompts.", "https://www.midjourney.com", "M"),
    AiTool("Leonardo AI", "Image", "Create and edit AI-generated images.", "https://leonardo.ai", "L"),
    AiTool("Runway", "Video", "AI tools for video creation and editing.", "https://runwayml.com", "R"),
    AiTool("ElevenLabs", "Audio", "AI voice generation and audio tools.", "https://elevenlabs.io", "E"),
    AiTool("CapCut", "Video", "Video editing with AI-powered creative tools.", "https://www.capcut.com", "▶"),
    AiTool("Zapier", "Automation", "Connect apps and automate repetitive workflows.", "https://zapier.com", "Z"),
    AiTool("GitHub Copilot", "Coding", "AI coding assistance inside your development workflow.", "https://github.com/features/copilot", "⌘"),
    AiTool("Cursor", "Coding", "AI-powered code editor for software development.", "https://www.cursor.com", "⌁")
)

private object SecureApiKeyStore {
    private const val PREFS = "ai_hub_secure_keys"
    private const val KEY_ALIAS = "ai_hub_api_key_encryption_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            .build())
        return generator.generateKey()
    }

    fun save(context: android.content.Context, provider: String, value: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val payload = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putString(provider, payload).apply()
    }

    fun exists(context: android.content.Context, provider: String): Boolean =
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).contains(provider)

    fun read(context: android.content.Context, provider: String): String? {
        return try {
            val payload = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getString(provider, null) ?: return null
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) { null }
    }

    fun remove(context: android.content.Context, provider: String) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().remove(provider).apply()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("ai_hub", MODE_PRIVATE)
        setContent {
            AiHubApp(
                initiallyEnabled = prefs.getStringSet("enabled_plugins", PluginRegistry.plugins.map { it.id }.toSet()) ?: emptySet(),
                onEnabledChanged = { prefs.edit().putStringSet("enabled_plugins", it.toSet()).apply() },
                onFavoritesChanged = { prefs.edit().putStringSet("favorites", it.toSet()).apply() },
                initialFavorites = prefs.getStringSet("favorites", emptySet()) ?: emptySet(),
                initialInstalledConnectors = prefs.getStringSet("installed_connectors", emptySet()) ?: emptySet(),
                initialActiveConnector = prefs.getString("active_connector", "ChatGPT") ?: "ChatGPT",
                onInstalledConnectorsChanged = { prefs.edit().putStringSet("installed_connectors", it.toSet()).apply() },
                onActiveConnectorChanged = { prefs.edit().putString("active_connector", it).apply() }
            )
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = Muted, fontSize = 13.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiHubApp(
    initiallyEnabled: Set<String>,
    initialFavorites: Set<String>,
    onEnabledChanged: (Set<String>) -> Unit,
    onFavoritesChanged: (Set<String>) -> Unit,
    initialInstalledConnectors: Set<String>,
    initialActiveConnector: String,
    onInstalledConnectorsChanged: (Set<String>) -> Unit,
    onActiveConnectorChanged: (String) -> Unit
) {
    val context = LocalContext.current
    var page by remember { mutableStateOf("Chat") }
    var drawerOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var sentMessages by remember { mutableStateOf(listOf<String>()) }
    var category by remember { mutableStateOf("All") }
    var enabled by remember { mutableStateOf(initiallyEnabled) }
    var favorites by remember { mutableStateOf(initialFavorites) }
    var selectedTool by remember { mutableStateOf<AiTool?>(null) }
    var showPluginStore by remember { mutableStateOf(false) }
    var showApiKeyManager by remember { mutableStateOf(false) }
    var installedConnectors by remember { mutableStateOf(initialInstalledConnectors) }
    var activeConnector by remember { mutableStateOf(initialActiveConnector) }
    val providerPlugins = listOf(
        AiTool("ChatGPT", "Assistant", "OpenAI assistant connector.", "https://chatgpt.com", "✳"),
        AiTool("Gemini", "Assistant", "Google AI assistant connector.", "https://gemini.google.com", "✦"),
        AiTool("Claude", "Assistant", "Anthropic assistant connector.", "https://claude.ai", "✺"),
        AiTool("Canva AI", "Design", "Canva design workspace connector.", "https://www.canva.com", "C"),
        AiTool("Perplexity", "Research", "AI search and research connector.", "https://www.perplexity.ai", "P"),
        AiTool("Microsoft Copilot", "Assistant", "Microsoft AI assistant connector.", "https://copilot.microsoft.com", "◎"),
        AiTool("DeepSeek", "Assistant", "DeepSeek AI assistant connector.", "https://chat.deepseek.com", "D"),
        AiTool("Poe", "Assistant", "Multi-model AI chat connector.", "https://poe.com", "P")
    )
    val categories = listOf("All", "Assistant", "Writing", "Research", "Design", "Image", "Video", "Audio", "Coding", "Business", "Productivity", "Presentation", "Automation")
    val filteredTools = tools.filter { (category == "All" || it.category == category) && (query.isBlank() || it.name.contains(query, true) || it.description.contains(query, true) || it.category.contains(query, true)) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Yellow, background = Bg, surface = Panel)) {
        Scaffold(containerColor = Bg) {
            Column(Modifier.fillMaxSize().padding(it).background(Bg)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { drawerOpen = !drawerOpen }) { Icon(Icons.Default.Menu, "Open menu", tint = Color.White) }
                    Spacer(Modifier.width(8.dp))
                    Text("AI HUB", color = Yellow, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Spacer(Modifier.weight(1f))
                    Text(activeConnector, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
                    FilterChip(
                        selected = page == "Chat",
                        onClick = { page = "Chat" },
                        label = { Text("Chat") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Yellow, selectedLabelColor = Color.Black)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = page == "Tools",
                        onClick = { page = "Tools" },
                        label = { Text("Tools") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Yellow, selectedLabelColor = Color.Black)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = page == "Plugins",
                        onClick = { page = "Plugins" },
                        label = { Text("Plugins") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Yellow, selectedLabelColor = Color.Black)
                    )
                }

                if (page == "Chat") {
                    Column(Modifier.fillMaxSize().padding(14.dp)) {
                        Text("Connected to: $activeConnector", color = Muted, fontSize = 12.sp)
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(sentMessages) { msg ->
                                Surface(color = Panel, shape = RoundedCornerShape(12.dp)) {
                                    Text(msg, color = Color.White, modifier = Modifier.padding(12.dp))
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = message,
                                onValueChange = { message = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text("Type prompt...", color = Muted) }
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(onClick = {
                                if (message.isNotBlank()) {
                                    sentMessages = sentMessages + message
                                    message = ""
                                }
                            }) {
                                Icon(Icons.Default.Send, "Send", tint = Yellow)
                            }
                        }
                    }
                } else if (page == "Tools") {
                    Column(Modifier.fillMaxSize().padding(14.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search tools...") }
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(categories) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredTools) { tool ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .background(Panel, RoundedCornerShape(12.dp))
                                        .clickable { selectedTool = tool }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tool.mark, color = Yellow, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(tool.name, color = Color.White, fontWeight = FontWeight.Bold)
                                        Text(tool.description, color = Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PluginRegistry.plugins) { plugin ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .background(Panel, RoundedCornerShape(12.dp))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(plugin.icon, color = Yellow, fontSize = 20.sp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(plugin.name, color = Color.White, fontWeight = FontWeight.Bold)
                                    Text(plugin.description, color = Muted, fontSize = 11.sp)
                                }
                                Switch(
                                    checked = enabled.contains(plugin.id),
                                    onCheckedChange = {
                                        val newSet = if (it) enabled + plugin.id else enabled - plugin.id
                                        enabled = newSet
                                        onEnabledChanged(newSet)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        selectedTool?.let { tool ->
            AlertDialog(
                onDismissRequest = { selectedTool = null },
                title = { Text(tool.name) },
                text = { Text(tool.description) },
                confirmButton = {
                    TextButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(tool.url)))
                        selectedTool = null
                    }) { Text("Open", color = Yellow) }
                },
                dismissButton = {
                    TextButton(onClick = { selectedTool = null }) { Text("Close") }
                }
            )
        }
    }
}
