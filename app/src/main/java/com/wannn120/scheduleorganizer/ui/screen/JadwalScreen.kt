package com.wannn120.scheduleorganizer.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wannn120.scheduleorganizer.data.entity.Schedule
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.wannn120.scheduleorganizer.ui.theme.TempoIndigo
import com.wannn120.scheduleorganizer.ui.theme.TempoPurple
import com.wannn120.scheduleorganizer.ui.theme.TempoViolet
import com.wannn120.scheduleorganizer.ui.theme.TempoGreen
import com.wannn120.scheduleorganizer.ui.theme.TempoAmber
import com.wannn120.scheduleorganizer.ui.theme.TempoPink
import androidx.compose.runtime.collectAsState
import java.text.SimpleDateFormat
import java.util.*
import com.wannn120.scheduleorganizer.ui.MainViewModel

@Composable
fun JadwalScreen(viewModel: MainViewModel) {
    val schedules by viewModel.allSchedules.collectAsState()
    val activeSchedules = schedules.filter { it.isActive }.sortedBy { it.time }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            HeaderSectionJadwal()
        }
        item {
            CalendarSection()
        }
        item {
            Text(
                text = "Timeline Hari Ini",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        if (activeSchedules.isEmpty()) {
            item {
                EmptyTimelineState()
            }
        } else {
            items(activeSchedules) { schedule ->
                TimelineItem(schedule)
            }
        }
        item {
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun EmptyTimelineState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "📋", fontSize = 48.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Belum ada jadwal.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun HeaderSectionJadwal() {
    val now = Date()
    val dateLabel = SimpleDateFormat("EEEE, d MMM yyyy", Locale("id")).format(now)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(TempoIndigo, TempoPurple)
                )
            )
            .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 20.dp)
    ) {
        Column {
            Text(
                text = "📋 Schedule Organizer",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp
            )
            Text(
                text = dateLabel,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun CalendarSection() {
    var calendarMonth by remember { mutableStateOf(Calendar.getInstance().get(Calendar.MONTH)) }
    var calendarYear by remember { mutableStateOf(Calendar.getInstance().get(Calendar.YEAR)) }
    
    val months = listOf("Januari", "Februari", "Maret", "April", "Mei", "Juni", "Juli", "Agustus", "September", "Oktober", "November", "Desember")

    Card(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (calendarMonth == 0) {
                            calendarMonth = 11
                            calendarYear--
                        } else {
                            calendarMonth--
                        }
                    },
                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                ) {
                    Text(text = "‹", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                
                Text(
                    text = "${months[calendarMonth]} $calendarYear",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                
                IconButton(
                    onClick = {
                        if (calendarMonth == 11) {
                            calendarMonth = 0
                            calendarYear++
                        } else {
                            calendarMonth++
                        }
                    },
                    modifier = Modifier.size(28.dp).background(MaterialTheme.colorScheme.background, RoundedCornerShape(8.dp))
                ) {
                    Text(text = "›", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            val days = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                days.forEach { day ->
                    Text(
                        text = day,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, calendarYear)
                set(Calendar.MONTH, calendarMonth)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val today = Calendar.getInstance()
            val isCurrentMonth = today.get(Calendar.MONTH) == calendarMonth && today.get(Calendar.YEAR) == calendarYear
            
            var currentDay = 1
            for (row in 0..5) {
                if (currentDay > daysInMonth) break
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    for (col in 0..6) {
                        if ((row == 0 && col < firstDayOfWeek) || currentDay > daysInMonth) {
                            Spacer(modifier = Modifier.size(32.dp).weight(1f))
                        } else {
                            val isToday = isCurrentMonth && today.get(Calendar.DAY_OF_MONTH) == currentDay
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isToday) TempoIndigo else Color.Transparent)
                                    .clickable { /* Date selection logic */ },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$currentDay",
                                    fontSize = 12.sp,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isToday) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            currentDay++
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun TimelineItem(schedule: Schedule) {
    val categoryColor = when (schedule.category.lowercase()) {
        "study" -> TempoIndigo
        "class" -> TempoViolet
        "sport" -> TempoGreen
        "rest" -> TempoAmber
        "personal" -> TempoPink
        else -> TempoIndigo
    }

    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Time Label
        Text(
            text = schedule.time,
            modifier = Modifier
                .width(48.dp)
                .padding(top = 12.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Right
        )
        
        // Dot and Line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(categoryColor)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .padding(2.dp)
                    .background(categoryColor) // Just to ensure visibility
            )
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
        
        // Card Content
        Card(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Box {
                // Left border indication
                Box(modifier = Modifier.fillMaxHeight().width(3.dp).background(categoryColor))
                
                Column(modifier = Modifier.padding(12.dp).padding(start = 3.dp)) {
                    Text(
                        text = schedule.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = schedule.category,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

private fun formatScheduleDays(days: String): String {
    if (days.isBlank()) return "Setiap hari"
    val dayLabels = mapOf(
        "1" to "Sen",
        "2" to "Sel",
        "3" to "Rab",
        "4" to "Kam",
        "5" to "Jum",
        "6" to "Sab",
        "7" to "Min"
    )
    return days.split(",")
        .mapNotNull { dayLabels[it.trim()] }
        .joinToString(" ")
        .ifBlank { "Setiap hari" }
}
