package com.wannn120.scheduleorganizer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random
import com.wannn120.scheduleorganizer.ui.model.ChatMessage
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import com.wannn120.scheduleorganizer.util.AISettings
import com.wannn120.scheduleorganizer.ai.LocalAIClient
import com.wannn120.scheduleorganizer.ai.OpenAIClient

object ChatAssistant {
    private val greetings = listOf("halo", "hai", "selamat", "pagi", "siang", "sore", "malam")
    private val gratitudeKeywords = listOf("terima kasih", "makasih", "sip", "oke", "ok", "thanks")
    private val support = listOf("konsultasi", "curhat", "stress", "motivas", "galau", "bingung", "emosi")
    private val conversationKeywords = listOf("ngobrol", "cerita", "ngomong", "sambil", "cek")
    private val scheduleKeywords = listOf("jadwal", "waktu", "atur", "planning", "rencana", "agenda", "istirahat", "kerja", "meeting")
    private val focusKeywords = listOf("fokus", "belajar", "tugas", "kerja", "rapat", "produktif", "konsentrasi", "disiplin")
    private val restKeywords = listOf("istirahat", "santai", "break", "lelah", "refresh", "tidur")
    private val effortKeywords = listOf("deadline", "sesuai", "tepat", "cepat", "terlambat", "target", "pengerjaan")
    private val moodKeywords = listOf("senang", "sedih", "cemas", "khawatir", "termotivasi", "stres", "bosan")
    private val questionWords = listOf("apa", "bagaimana", "kenapa", "mengapa", "kapan", "boleh", "bisa")

    private val fallbackResponses = listOf(
        "Coba ceritakan lebih rinci: apakah kamu ingin bantuan mengatur jadwal, fokus, atau pengingat?",
        "Saya bisa bantu atur jam belajar, rekomendasi rutinitas, atau tips fokus. Apa yang ingin kamu tanyakan?",
        "Kalau kamu sedang bingung, mulai dengan tujuan utama hari ini. Saya bantu susun langkahnya."
    )

    fun getResponse(message: String): String {
        val text = message.lowercase().trim()
        if (text.isBlank()) return "Silakan tulis pertanyaanmu tentang jadwal, fokus, atau pengingat."

        if (gratitudeKeywords.any { it in text }) {
            return "Sama-sama! Kalau kamu ingin saran lanjutan, tinggal ketik saja lagi."
        }

        val responseParts = mutableListOf<String>()
        if (greetings.any { it in text }) {
            responseParts.add("Halo! Aku siap bantu atur waktu dan jadwalmu.")
        }

        when {
            support.any { it in text } || moodKeywords.any { it in text } -> responseParts.add(
                "Kalau kamu butuh konsultasi, ceritakan apa yang paling membuatmu bingung sekarang. Aku bantu susun langkah dan prioritas.")
            conversationKeywords.any { it in text } -> responseParts.add(
                "Silakan ngobrol bebas. Kalau kamu butuh saran jadwal, aku bisa bantu atur dari situasi harianmu.")
            scheduleKeywords.any { it in text } -> responseParts.add(
                "Coba mulai dengan menulis tiga prioritas teratas hari ini, lalu bagi waktu untuk masing-masing tugas.")
            focusKeywords.any { it in text } -> responseParts.add(
                "Untuk fokus, gunakan sesi 25 menit kerja dan 5 menit istirahat. Ulangi sampai target selesai.")
            restKeywords.any { it in text } -> responseParts.add(
                "Jangan lupa sisihkan waktu istirahat singkat agar energi tetap stabil dan produktivitas berkelanjutan.")
            effortKeywords.any { it in text } -> responseParts.add(
                "Atur alarm pengingat 10-15 menit sebelum deadline agar kamu punya waktu persiapan.")
        }

        if (questionWords.any { it in text } && responseParts.isEmpty()) {
            responseParts.add("Saya bisa beri saran yang lebih spesifik jika kamu sebutkan jenis tugas, tujuan, atau waktu yang ingin diatur.")
        }

        if (responseParts.isEmpty()) {
            return when {
                text.length > 40 -> "Coba ceritakan kondisi kamu sekarang, misalnya apakah kamu ingin menata jadwal belajar, kerja, atau istirahat." 
                else -> fallbackResponses.random(Random(System.currentTimeMillis()))
            }
        }

        return responseParts.joinToString(" ")
    }
}

@Composable
fun ChatScreen(viewModel: com.wannn120.scheduleorganizer.ui.MainViewModel) {
    val context = LocalContext.current
    var inputText by rememberSaveable { mutableStateOf("") }
    val messages = viewModel.messages
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // create AI client based on settings; recreate when provider/key/model change
    val provider = AISettings.getProvider(context)
    val apiKey = AISettings.getApiKey(context)
    val model = AISettings.getModel(context)
    // aiClient is not used directly here; MainViewModel handles selection/requests

    Scaffold(snackbarHost = { SnackbarHost(hostState = snackbarHostState) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
                .padding(innerPadding)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Chat AI", fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text("Tanya tips waktu dan jadwal secara cepat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = {
                    viewModel.clearConversationHistory(context)
                    scope.launch { snackbarHostState.showSnackbar("Riwayat chat dibersihkan") }
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Bersihkan Riwayat")
                }
            }

            LaunchedEffect(Unit) {
                viewModel.loadChatHistory(context)
            }

            // Provider quick-select
            var selectedProvider by remember { mutableStateOf(AISettings.getProvider(context)) }
            var showProviderDialog by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Provider: ", modifier = Modifier.padding(end = 8.dp))
                if (selectedProvider == AISettings.Provider.LOCAL) {
                    Button(onClick = { selectedProvider = AISettings.Provider.LOCAL; AISettings.setProvider(context, AISettings.Provider.LOCAL) }) { Text("Local") }
                } else {
                    OutlinedButton(onClick = { selectedProvider = AISettings.Provider.LOCAL; AISettings.setProvider(context, AISettings.Provider.LOCAL) }) { Text("Local") }
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (selectedProvider == AISettings.Provider.OPENAI) {
                    Button(onClick = { selectedProvider = AISettings.Provider.OPENAI; showProviderDialog = true }) { Text("OpenAI") }
                } else {
                    OutlinedButton(onClick = { selectedProvider = AISettings.Provider.OPENAI; showProviderDialog = true }) { Text("OpenAI") }
                }
            }

            if (showProviderDialog) {
                var apiKeyInput by remember { mutableStateOf(AISettings.getApiKey(context)) }
                var modelInput by remember { mutableStateOf(AISettings.getModel(context)) }
                var validating by remember { mutableStateOf(false) }
                AlertDialog(
                    onDismissRequest = { showProviderDialog = false },
                    title = { Text("Set OpenAI Config") },
                    text = {
                        Column {
                            TextField(value = apiKeyInput, onValueChange = { apiKeyInput = it }, label = { Text("OpenAI API Key") }, singleLine = true)
                            Spacer(modifier = Modifier.height(8.dp))
                            TextField(value = modelInput, onValueChange = { modelInput = it }, label = { Text("Model (optional)") }, singleLine = true)
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            // validate API key before saving
                            validating = true
                            scope.launch {
                                val client = OpenAIClient(apiKeyInput.trim(), modelInput.ifBlank { "gpt-3.5-turbo" })
                                val ok = try { client.validate() } catch (_: Exception) { false }
                                validating = false
                                if (ok) {
                                    AISettings.setApiKey(context, apiKeyInput.trim())
                                    AISettings.setModel(context, modelInput.ifBlank { "gpt-3.5-turbo" })
                                    AISettings.setProvider(context, AISettings.Provider.OPENAI)
                                    selectedProvider = AISettings.Provider.OPENAI
                                    snackbarHostState.showSnackbar("API key valid dan disimpan")
                                    showProviderDialog = false
                                } else {
                                    snackbarHostState.showSnackbar("API key tidak valid — periksa kembali")
                                }
                            }
                        }) { if (validating) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Simpan") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showProviderDialog = false }) { Text("Kembali") }
                    }
                )
            }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = if (message.user) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                    else CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (message.user) "Kamu" else "AI",
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = message.text)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // history is loaded by MainViewModel on init

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Tanya tentang jadwal, fokus, atau alarm") }
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    if (inputText.isNotBlank() && !viewModel.isChatLoading.value) {
                        val prompt = inputText.trim()
                        inputText = ""
                        focusManager.clearFocus()
                        viewModel.sendMessage(context, prompt)
                    }
                },
                shape = CircleShape
            ) {
                if (viewModel.isChatLoading.value) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.Send, contentDescription = "Kirim")
            }
        }
    }
    }
    }

