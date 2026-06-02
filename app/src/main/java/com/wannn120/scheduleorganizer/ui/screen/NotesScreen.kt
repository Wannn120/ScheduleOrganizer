package com.wannn120.scheduleorganizer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.wannn120.scheduleorganizer.ui.MainViewModel
import com.wannn120.scheduleorganizer.util.DailyNotesManager

@Composable
fun NotesScreen(viewModel: MainViewModel, onOpenProfile: () -> Unit, onOpenChat: () -> Unit) {
    val context = LocalContext.current
    var noteText by rememberSaveable { mutableStateOf(DailyNotesManager.getDailyNote(context)) }
    var lastSaved by rememberSaveable { mutableStateOf(DailyNotesManager.getLastSavedDate(context)) }
    var menuExpanded by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text("Notes Harian", fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        Text("Simpan ide dan jadwal dalam satu tempat.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp),
            label = { Text("Tulis catatan harian") },
            placeholder = { Text("Contoh: Selesaikan tugas jam 10, istirahat jam 12.") },
            shape = RoundedCornerShape(16.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(lastSaved, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                coroutineScope.launch {
                    DailyNotesManager.saveDailyNote(context, noteText)
                    lastSaved = DailyNotesManager.getLastSavedDate(context)
                    snackbarHostState.showSnackbar("Catatan harian berhasil disimpan")
                }
            },
            modifier = Modifier.align(Alignment.End),
            shape = CircleShape
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Simpan")
        }

        Spacer(modifier = Modifier.height(24.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Tips Jadwal", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text("- Prioritaskan tugas penting di pagi hari.")
                Text("- Bagi waktu 25 menit belajar dan 5 menit istirahat.")
                Text("- Tinjau catatan harian setiap malam untuk persiapan besok.")
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        SnackbarHost(hostState = snackbarHostState)
    }
}
