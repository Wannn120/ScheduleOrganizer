package com.example.scheduleorganizer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class TourTarget {
    HOME, MENU, FAB, SCHEDULE, TASK, NOTES, CHAT, PROFILE
}

private data class TourStep(
    val title: String,
    val description: String,
    val hintTitle: String,
    val hintText: String,
    val icon: ImageVector,
    val target: TourTarget
)

@Composable
private fun TourSpotlight(target: TourTarget) {
    Card(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            when (target) {
                TourTarget.HOME -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Home Overview", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Home, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text("Ringkasan harian", style = MaterialTheme.typography.bodyLarge)
                                Text("Lihat jadwal, tugas, dan catatan lebih cepat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                TourTarget.MENU -> {
                    Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Menu 3-titik", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Klik ikon 3-titik untuk membuka navigasi cepat.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                TourTarget.FAB -> {
                    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tombol +", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Tergantung halaman aktif, tombol + akan menambah Jadwal atau Tugas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
                TourTarget.SCHEDULE -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Tab Jadwal", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            PillChip("Jadwal", true)
                            PillChip("Tugas", false)
                            PillChip("Notes", false)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Tandai jadwal aktif agar pengingat muncul.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TourTarget.TASK -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Tab Tugas", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            PillChip("Jadwal", false)
                            PillChip("Tugas", true)
                            PillChip("Notes", false)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("Tambah tugas dan atur prioritas untuk deadline yang lebih jelas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TourTarget.NOTES -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Halaman Notes", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.NoteAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text("Tulis catatan harian lalu tekan Simpan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                TourTarget.CHAT -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Chat AI", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.ChatBubble, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text("Ketik pertanyaan seperti 'Bantu atur jadwal saya'.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                TourTarget.PROFILE -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Text("Profil", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Text("Atur durasi fokus, nada alarm, dan backup data.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillChip(text: String, selected: Boolean) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        tonalElevation = if (selected) 4.dp else 0.dp
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TourHint(step: TourStep) {
    Card(
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), shape = RoundedCornerShape(44.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(28.dp))
                        .border(BorderStroke(2.dp, MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(step.icon, contentDescription = null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(step.hintTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(step.hintText, style = MaterialTheme.typography.bodyMedium, lineHeight = 20.sp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Ketuk di sini untuk melanjutkan",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), shape = RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun TourGuideScreen(
    onSkip: () -> Unit,
    onFinish: () -> Unit
) {
    val tourSteps = listOf(
        TourStep(
            title = "Selamat datang di Schedule Organizer",
            description = "Aplikasi ini membantu kamu mengelola jadwal, tugas, catatan, dan pengingat dengan lebih teratur.",
            hintTitle = "Mulai dari Home",
            hintText = "Halaman Home menunjukkan ringkasan kegiatan, pengingat cepat, dan shortcut Notes.",
            icon = Icons.Default.Home,
            target = TourTarget.HOME
        ),
        TourStep(
            title = "Buka Menu 3-Titik",
            description = "Ketuk ikon 3-titik di pojok atas untuk membuka navigasi cepat.",
            hintTitle = "Gunakan untuk...",
            hintText = "Akses cepat ke Profil, Chat AI, Panduan, dan fitur penting lainnya.",
            icon = Icons.Default.MoreVert,
            target = TourTarget.MENU
        ),
        TourStep(
            title = "Tambah Jadwal atau Tugas",
            description = "Klik tombol + di pojok kanan bawah untuk menambahkan item sesuai halaman aktif.",
            hintTitle = "Perhatikan halaman aktif",
            hintText = "Jika kamu berada di Tugas, tombol + menambah tugas. Jika di Jadwal, tombol + menambah jadwal.",
            icon = Icons.Default.Add,
            target = TourTarget.FAB
        ),
        TourStep(
            title = "Kelola Jadwal",
            description = "Di tab Jadwal, kamu bisa melihat agenda harian dan menyalakan pengingat untuk setiap jadwal.",
            hintTitle = "Aktifkan jadwal",
            hintText = "Pastikan jadwal diaktifkan agar alarm pengingat muncul tepat waktu.",
            icon = Icons.Default.CalendarToday,
            target = TourTarget.SCHEDULE
        ),
        TourStep(
            title = "Kelola Tugas",
            description = "Di tab Tugas, kamu bisa menambahkan tugas, memberi prioritas, dan melihat deadline.",
            hintTitle = "Mulai tambah tugas",
            hintText = "Gunakan tombol + untuk tambah tugas baru dan pilih mata kuliah jika perlu.",
            icon = Icons.Default.CheckCircle,
            target = TourTarget.TASK
        ),
        TourStep(
            title = "Catatan Harian",
            description = "Di Notes, simpan ide dan perencanaan harian agar kamu tidak lupa.",
            hintTitle = "Klik Simpan",
            hintText = "Tekan Simpan setiap kali kamu selesai menulis supaya catatan tersimpan.",
            icon = Icons.Default.NoteAlt,
            target = TourTarget.NOTES
        ),
        TourStep(
            title = "Chat AI",
            description = "Gunakan Chat untuk mendapat saran fokus, jadwal, dan manajemen waktu.",
            hintTitle = "Tanya asisten virtual",
            hintText = "Contoh: 'Bagaimana cara fokus hari ini?' atau 'Buatkan jadwal belajar'.",
            icon = Icons.Default.ChatBubble,
            target = TourTarget.CHAT
        ),
        TourStep(
            title = "Pengaturan dan Profil",
            description = "Di Profil, kamu bisa atur durasi fokus, suara alarm, dan backup data.",
            hintTitle = "Sesuaikan preferensimu",
            hintText = "Setel fokus 1-120 menit dan pilih nada alarm favoritmu.",
            icon = Icons.Default.Person,
            target = TourTarget.PROFILE
        )
    )
    var currentStep by rememberSaveable { mutableStateOf(0) }
    val step = tourSteps[currentStep]
    val scrollState = rememberScrollState()

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Panduan Penggunaan",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "Ikuti langkah berikut untuk menguasai fitur utama aplikasi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Text(text = "Step ${currentStep + 1} dari ${tourSteps.size}", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(text = step.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = step.description, style = MaterialTheme.typography.bodyLarge, lineHeight = 22.sp)
                        Spacer(modifier = Modifier.height(20.dp))
                        TourHint(step)
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onSkip) {
                        Text("Lewati")
                    }
                    Text(text = "${currentStep + 1}/${tourSteps.size}", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.width(56.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = { if (currentStep > 0) currentStep -= 1 },
                        enabled = currentStep > 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Sebelumnya")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sebelumnya")
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (currentStep < tourSteps.lastIndex) {
                                currentStep += 1
                            } else {
                                onFinish()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (currentStep < tourSteps.lastIndex) "Selanjutnya" else "Selesai")
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Selanjutnya")
                    }
                }
            }
        }
    }
}


