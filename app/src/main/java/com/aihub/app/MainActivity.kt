package com.aihub.app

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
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

    fun read(context: android.content.Context, provider: String): String? = try {
        val payload = context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getString(provider, null) ?: return null
        val parts = payload.split(":", limit = 2)
        if (parts.size != 2) return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
    } catch (_: Exception) { null }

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
    var selectedPlugin by remember { mutableStateOf<NativePlugin?>(null) }
    var showPluginStore by remember { mutableStateOf(false) }
    var showApiKeyManager by remember { mutableStateOf(false) }
    var installedConnectors by remember { mutableStateOf(initialInstalledConnectors) }
    var activeConnector by remember { mutableStateOf(initialActiveConnector) }
    val providerPlugins = listOf(
        AiTool("ChatGPT", "Assistant", "OpenAI assistant connector. Requires the ChatGPT app or website account.", "https://chatgpt.com", "✳"),
        AiTool("Gemini", "Assistant", "Google AI assistant connector.", "https://gemini.google.com", "✦"),
        AiTool("Claude", "Assistant", "Anthropic assistant connector.", "https://claude.ai", "✺"),
        AiTool("Canva AI", "Design", "Canva design and AI workspace connector.", "https://www.canva.com", "C"),
        AiTool("Perplexity", "Research", "AI search and research connector.", "https://www.perplexity.ai", "P"),
        AiTool("Microsoft Copilot", "Assistant", "Microsoft AI assistant connector.", "https://copilot.microsoft.com", "◎"),
        AiTool("DeepSeek", "Assistant", "DeepSeek AI assistant connector.", "https://chat.deepseek.com", "D"),
        AiTool("Poe", "Assistant", "Multi-model AI chat connector.", "https://poe.com", "P")
    )
    val categories = listOf("All", "Assistant", "Writing", "Research", "Design", "Image", "Video", "Audio", "Coding", "Business", "Productivity", "Presentation", "Automation")
    val filteredTools = tools.filter { (category == "All" || it.category == category) && (query.isBlank() || it.name.contains(query, true) || it.description.contains(query, true) || it.category.contains(query, true)) }

    MaterialTheme(colorScheme = darkColorScheme(primary = Yellow, background = Bg, surface = Panel)) {
        Scaffold(containerColor = Bg) { padding ->
            if (drawerOpen) {
                Column(Modifier.fillMaxSize().padding(padding).background(Bg).padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { drawerOpen = false }) { Icon(Icons.Default.ArrowBack, "Back", tint = Yellow) }
                        Text("AI HUB MENU", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
                    }
                    Spacer(Modifier.height(20.dp))
                    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("PLUGINS", color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
                            Text("Add and manage your AI connectors", color = Muted, fontSize = 11.sp)
                        }
                        FilledIconButton(onClick = { showPluginStore = true }, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Yellow, contentColor = Color.Black)) { Icon(Icons.Default.Add, "Add plugin") }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = { showApiKeyManager = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Yellow)) {
                        Icon(Icons.Default.Key, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("API KEY MANAGER", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("INSTALLED PLUGINS", color = Yellow, fontWeight = FontWeight.Bold, fontSize = 11.sp, letterSpacing = 1.sp)
                    if (installedConnectors.isEmpty()) {
                        EmptyState("No AI plugins added yet. Tap + to browse ChatGPT, Gemini, Claude, Canva AI and more.")
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.weight(1f, fill = false)) {
                            items(providerPlugins.filter { installedConnectors.contains(it.name) }, key = { it.name }) { provider ->
                                Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).clickable { activeConnector = provider.name; onActiveConnectorChanged(provider.name); drawerOpen = false }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(40.dp).background(Color(0xFF292929), CircleShape), contentAlignment = Alignment.Center) { Text(provider.mark, color = Yellow, fontWeight = FontWeight.Bold, fontSize = 19.sp) }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) { Text(provider.name, color = Color.White, fontWeight = FontWeight.Bold); Text(if (activeConnector == provider.name) "ACTIVE" else "ADDED", color = Yellow, fontSize = 9.sp) }
                                    if (activeConnector == provider.name) Icon(Icons.Default.CheckCircle, null, tint = Yellow)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Divider(color = Color.DarkGray)
                    Spacer(Modifier.height(12.dp))
                    Text("Developer", color = Muted, fontSize = 10.sp)
                    Text("MD Mobasshir Pathan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("https://t.me/Pathan_premium_apps_store", color = Yellow, fontSize = 11.sp, modifier = Modifier.clickable { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/Pathan_premium_apps_store"))) })
                }
            } else {
                Column(Modifier.fillMaxSize().padding(padding).background(Bg)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { drawerOpen = true }) { Icon(Icons.Default.Menu, "Open menu", tint = Color.White, modifier = Modifier.size(27.dp)) }
                        Box(Modifier.size(38.dp).background(Yellow, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) { Text("AI", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 17.sp) }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text("AI HUB", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp); Text("NATIVE AI PLUGINS", color = Muted, fontSize = 8.sp, letterSpacing = 1.3.sp) }
                        Text(activeConnector, color = Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp)) {
                        if (sentMessages.isEmpty()) {
                            Spacer(Modifier.height(50.dp))
                            Text("YOUR AI WORKSPACE", color = Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("What can I help you with?", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 33.sp)
                            Spacer(Modifier.height(8.dp))
                            Text("Choose an AI plugin from the menu, then open its service to continue your conversation.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                            Spacer(Modifier.height(25.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SuggestionChip("Business idea") { message = "Help me develop a business idea" }
                                SuggestionChip("Write content") { message = "Help me write content" }
                            }
                        } else {
                            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(sentMessages) { sent ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        Text(sent, color = Color.Black, modifier = Modifier.widthIn(max = 300.dp).background(Yellow, RoundedCornerShape(16.dp)).padding(13.dp), fontSize = 14.sp)
                                    }
                                    Text("Ready to continue with $activeConnector. This app does not transmit prompts to the provider or access its private API.", color = Muted, fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(end = 28.dp))
                                    Button(onClick = {
                                        val providerUrl = providerPlugins.firstOrNull { it.name == activeConnector }?.url ?: "https://chatgpt.com"
                                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(providerUrl)))
                                    }, colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Color.Black)) { Text("OPEN $activeConnector", fontWeight = FontWeight.Bold, fontSize = 10.sp) }
                                }
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(start = 15.dp, end = 7.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = message, onValueChange = { message = it }, modifier = Modifier.weight(1f), placeholder = { Text("Message AI HUB...", color = Muted) }, minLines = 1, maxLines = 4, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent, focusedTextColor = Color.White, unfocusedTextColor = Color.White, cursorColor = Yellow), keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences))
                            IconButton(onClick = { if (message.isNotBlank()) { sentMessages = sentMessages + message.trim(); message = "" } }, enabled = message.isNotBlank(), modifier = Modifier.background(Yellow, CircleShape)) { Icon(Icons.Default.Send, "Send message", tint = Color.Black) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Plugin: $activeConnector", color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                            Text("Manage plugins", color = Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { drawerOpen = true })
                        }
                    }
                }
            }
        }

        if (showPluginStore) {
            AlertDialog(onDismissRequest = { showPluginStore = false }, containerColor = Panel,
                title = { Text("ADD AI PLUGINS", color = Color.White, fontWeight = FontWeight.ExtraBold) },
                text = { LazyColumn(Modifier.heightIn(max = 440.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(providerPlugins, key = { it.name }) { provider ->
                        Row(Modifier.fillMaxWidth().background(Color(0xFF242424), RoundedCornerShape(12.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).background(Panel, CircleShape), contentAlignment = Alignment.Center) { Text(provider.mark, color = Yellow, fontWeight = FontWeight.Bold) }
                            Spacer(Modifier.width(9.dp))
                            Column(Modifier.weight(1f)) { Text(provider.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp); Text(provider.category, color = Yellow, fontSize = 9.sp); Text(provider.description, color = Muted, fontSize = 9.sp, maxLines = 2) }
                            if (installedConnectors.contains(provider.name)) Text("ADDED", color = Yellow, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            else TextButton(onClick = { installedConnectors = installedConnectors + provider.name; onInstalledConnectorsChanged(installedConnectors); activeConnector = provider.name; onActiveConnectorChanged(provider.name) }) { Text("ADD +", color = Yellow, fontWeight = FontWeight.Bold) }
                        }
                    }
                } },
                confirmButton = { TextButton(onClick = { showPluginStore = false; drawerOpen = true }) { Text("DONE", color = Yellow) } }
            )
        }
        if (showApiKeyManager) {
            ApiKeyManagerDialog(onClose = { showApiKeyManager = false })
        }
        selectedTool?.let { tool ->
            AlertDialog(onDismissRequest = { selectedTool = null }, containerColor = Panel,
                title = { Text(tool.name, color = Color.White, fontWeight = FontWeight.Bold) },
                text = { Column { Text(tool.category.uppercase(), color = Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); Text(tool.description, color = Color.LightGray); Spacer(Modifier.height(8.dp)); Text("This opens the provider website. Its own account or subscription may be required.", color = Muted, fontSize = 11.sp) } },
                confirmButton = { TextButton(onClick = { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(tool.url))); selectedTool = null }) { Text("OPEN WEBSITE", color = Yellow, fontWeight = FontWeight.Bold) } },
                dismissButton = { TextButton(onClick = { selectedTool = null }) { Text("CLOSE", color = Muted) } }
            )
        }
        selectedPlugin?.let { plugin -> PluginDialog(plugin = plugin, onClose = { selectedPlugin = null }) }
    }
}

@Composable private fun SuggestionChip(label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Panel, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Color.DarkGray)) {
        Text(label, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp))
    }
}

@Composable private fun Stat(value: String, label: String) { Column { Text(value, color = Yellow, fontWeight = FontWeight.Black, fontSize = 20.sp); Text(label, color = Muted, fontSize = 8.sp, letterSpacing = .6.sp) } }
@Composable private fun SectionHeading(title: String, count: Int) { Row(verticalAlignment = Alignment.CenterVertically) { Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f)); Text("$count ITEMS", color = Muted, fontSize = 10.sp) } }
@Composable private fun EmptyState(message: String) { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { Text(message, color = Muted) } }

@Composable
private fun PluginCard(plugin: NativePlugin, enabled: Boolean, onToggle: (Boolean) -> Unit, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(17.dp)).clickable { onOpen() }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).background(Color(0xFF242424), CircleShape), contentAlignment = Alignment.Center) { Text(plugin.icon, color = Yellow, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(plugin.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(plugin.category.uppercase(), color = Yellow, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(plugin.description, color = Muted, fontSize = 10.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Switch(checked = enabled, onCheckedChange = onToggle, colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = Yellow))
    }
}

@Composable
private fun PluginDialog(plugin: NativePlugin, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, containerColor = Panel,
        title = { Text(plugin.name, color = Color.White, fontWeight = FontWeight.Bold) },
        text = { Column(Modifier.fillMaxWidth()) {
            Text(plugin.description, color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            when (plugin.id) {
                "prompt_studio" -> PromptStudio()
                "business_planner" -> BusinessPlanner()
                "text_toolkit" -> TextToolkit()
                "idea_spark" -> IdeaSpark()
                else -> Text("Plugin screen is not available.", color = Muted)
            }
        } },
        confirmButton = { TextButton(onClick = onClose) { Text("DONE", color = Yellow, fontWeight = FontWeight.Bold) } }
    )
}

@Composable private fun PromptStudio() {
    var task by remember { mutableStateOf("Create a business plan") }
    var audience by remember { mutableStateOf("New entrepreneurs") }
    var tone by remember { mutableStateOf("Professional and clear") }
    var output by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallField("What should the AI do?", task) { task = it }
        SmallField("Target audience", audience) { audience = it }
        SmallField("Tone / style", tone) { tone = it }
        Button(onClick = { output = "You are an expert assistant.\nTask: $task\nTarget audience: $audience\nTone: $tone\nProvide a practical, structured answer with clear steps and examples." }, colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Color.Black), modifier = Modifier.fillMaxWidth()) { Text("GENERATE PROMPT", fontWeight = FontWeight.Bold) }
        if (output.isNotBlank()) OutputPanel(output)
    }
}

@Composable private fun BusinessPlanner() {
    var idea by remember { mutableStateOf("") }
    var audience by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SmallField("Business idea", idea) { idea = it }
        SmallField("Target customers", audience) { audience = it }
        Button(onClick = { output = "BUSINESS PLAN STARTER\n\nIdea: $idea\nTarget customers: $audience\n\n1. Problem to solve\n2. Product or service\n3. Customer research\n4. Pricing and revenue model\n5. Marketing channels\n6. Startup costs\n7. First 30-day action plan\n\nResearch and validate each assumption before investing." }, enabled = idea.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Color.Black), modifier = Modifier.fillMaxWidth()) { Text("BUILD PLAN OUTLINE", fontWeight = FontWeight.Bold) }
        if (output.isNotBlank()) OutputPanel(output)
    }
}

@Composable private fun TextToolkit() {
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Enter or paste text") }, minLines = 3, colors = fieldColors())
        Text("Words: ${input.trim().split(Regex("\\s+")).count { it.isNotBlank() }}  •  Characters: ${input.length}", color = Yellow, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallAction("UPPERCASE") { output = input.uppercase() }
            SmallAction("lowercase") { output = input.lowercase() }
            SmallAction("Title Case") { output = input.split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } } }
        }
        if (output.isNotBlank()) OutputPanel(output)
    }
}

@Composable private fun IdeaSpark() {
    var category by remember { mutableStateOf("Online business") }
    var output by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Choose an idea area", color = Muted, fontSize = 11.sp)
        var expanded by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(category, color = Color.White); Spacer(Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null, tint = Yellow) }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                listOf("Online business", "Student services", "Content creation", "Local services").forEach { item -> DropdownMenuItem(text = { Text(item) }, onClick = { category = item; expanded = false }) }
            }
        }
        Button(onClick = { output = when (category) {
            "Student services" -> "1. Peer tutoring coordination\n2. Study-note organization service\n3. Student club event support\n4. Second-hand textbook exchange\n5. Presentation design service"
            "Content creation" -> "1. Short educational video series\n2. Local business social media packages\n3. Newsletter for a niche audience\n4. Product comparison channel\n5. Beginner-friendly tutorial library"
            "Local services" -> "1. Neighborhood delivery coordination\n2. Small-shop digital catalog setup\n3. Home organization service\n4. Local event photography coordination\n5. Repair-service booking directory"
            else -> "1. Niche online learning resources\n2. Digital templates for small businesses\n3. Local product discovery directory\n4. Simple appointment booking service\n5. Social media content packages"
        } + "\n\nValidate demand, costs, and local rules before starting." }, colors = ButtonDefaults.buttonColors(containerColor = Yellow, contentColor = Color.Black), modifier = Modifier.fillMaxWidth()) { Text("GENERATE IDEAS", fontWeight = FontWeight.Bold) }
        if (output.isNotBlank()) OutputPanel(output)
    }
}

@Composable private fun SmallField(label: String, value: String, onValue: (String) -> Unit) { OutlinedTextField(value = value, onValueChange = onValue, modifier = Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true, colors = fieldColors()) }
@Composable private fun fieldColors() = OutlinedTextFieldDefaults.colors(focusedBorderColor = Yellow, unfocusedBorderColor = Color.DarkGray, focusedTextColor = Color.White, unfocusedTextColor = Color.White, focusedLabelColor = Yellow, unfocusedLabelColor = Muted, cursorColor = Yellow)
@Composable private fun OutputPanel(text: String) { Column(Modifier.fillMaxWidth().background(Color(0xFF242424), RoundedCornerShape(12.dp)).padding(10.dp)) { Text("RESULT", color = Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold); Spacer(Modifier.height(5.dp)); Text(text, color = Color.White, fontSize = 12.sp) } }
@Composable private fun SmallAction(label: String, action: () -> Unit) { OutlinedButton(onClick = action, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = Yellow)) { Text(label, fontSize = 9.sp) } }

@Composable
private fun ToolCard(tool: AiTool, saved: Boolean, onSave: () -> Unit, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(17.dp)).clickable { onClick() }.padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(49.dp).background(Color(0xFF242424), CircleShape), contentAlignment = Alignment.Center) { Text(tool.mark, color = Yellow, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(tool.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(tool.category.uppercase(), color = Yellow, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text(tool.description, color = Muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
        }
        IconButton(onClick = onSave) { Icon(if (saved) Icons.Default.Favorite else Icons.Default.FavoriteBorder, contentDescription = "Save", tint = if (saved) Yellow else Muted) }
        Icon(Icons.Default.ChevronRight, null, tint = Yellow)
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApiKeyManagerDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val providers = listOf("Gemini", "OpenAI", "Anthropic (Claude)", "DeepSeek")
    var provider by remember { mutableStateOf(providers.first()) }
    var keyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(SecureApiKeyStore.exists(context, provider)) }
    var status by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Panel,
        title = { Text("API KEY MANAGER", color = Color.White, fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose an AI provider", color = Muted, fontSize = 12.sp)
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)) {
                        Text(provider, modifier = Modifier.weight(1f)); Icon(Icons.Default.ArrowDropDown, null, tint = Yellow)
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        providers.forEach { name -> DropdownMenuItem(text = { Text(name) }, onClick = {
                            provider = name; keyInput = ""; saved = SecureApiKeyStore.exists(context, name); status = ""; expanded = false
                        }) }
                    }
                }
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Paste API Key") },
                    placeholder = { Text("Enter key here") },
                    singleLine = true,
                    visualTransformation = if (showKey) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    trailingIcon = { IconButton(onClick = { showKey = !showKey }) { Icon(if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility, null, tint = Muted) } },
                    colors = fieldColors()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = showKey, onCheckedChange = { showKey = it }, colors = CheckboxDefaults.colors(checkedColor = Yellow, checkmarkColor = Color.Black))
                    Text("Show key", color = Muted, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text(if (saved) "KEY SAVED" else "NO KEY SAVED", color = if (saved) Yellow else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text("Keys are encrypted on this device using Android Keystore. Never share your key or add it to public source code.", color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
                if (status.isNotBlank()) Text(status, color = Yellow, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (keyInput.isBlank()) status = "Enter an API key first."
                else try { SecureApiKeyStore.save(context, provider, keyInput.trim()); keyInput = ""; saved = true; status = "Encrypted key saved on this device." }
                catch (_: Exception) { status = "Could not save the key on this device." }
            }) { Text("SAVE KEY", color = Yellow, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { SecureApiKeyStore.remove(context, provider); saved = false; keyInput = ""; status = "Saved key removed." }) { Text("REMOVE", color = Color(0xFFFF8A80)) }
                TextButton(onClick = onClose) { Text("DONE", color = Muted) }
            }
        }
    )
}
