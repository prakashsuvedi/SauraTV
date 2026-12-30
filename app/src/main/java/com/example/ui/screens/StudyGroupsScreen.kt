package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ChannelEntity
import com.example.data.model.StudyFocusPhase
import com.example.data.model.StudyGroupRoomDoc
import com.example.ui.components.ChannelMediaArtwork
import com.example.ui.components.MediaAspectClass
import com.example.ui.components.genreBackdropRes
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.OttMainUiState
import kotlinx.coroutines.delay

@Composable
fun StudyGroupsScreen(
    state: OttMainUiState,
    onSelectStudyGroup: (String) -> Unit,
    onCreateStudyGroup: (
        title: String,
        subjectArea: String,
        description: String,
        activeStreamId: String?,
        activeStreamTitle: String?,
        focusDurationMin: Int,
        breakDurationMin: Int
    ) -> Unit,
    onJoinOrUpdateGoal: (StudyGroupRoomDoc, goalText: String, completed: Boolean) -> Unit,
    onTogglePomodoroPhase: (StudyGroupRoomDoc) -> Unit,
    onPostStudyNote: (StudyGroupRoomDoc, timestampLabel: String, noteText: String) -> Unit,
    onPlayCourse: (ChannelEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedSubject by rememberSaveable { mutableStateOf("All") }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var goalInput by rememberSaveable { mutableStateOf("") }
    var goalCompleted by rememberSaveable { mutableStateOf(false) }
    var noteTimeInput by rememberSaveable { mutableStateOf("08:15") }
    var noteBodyInput by rememberSaveable { mutableStateOf("") }

    val filteredRooms = remember(state.studyGroups, selectedSubject) {
        if (selectedSubject == "All") state.studyGroups
        else state.studyGroups.filter { it.subjectArea.contains(selectedSubject, ignoreCase = true) }
            .ifEmpty { state.studyGroups }
    }
    val selectedRoom = remember(filteredRooms, state.studyGroups, state.selectedStudyGroupId) {
        state.studyGroups.firstOrNull { it.id == state.selectedStudyGroupId }
            ?: filteredRooms.firstOrNull()
    }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(selectedRoom?.id, selectedRoom?.phaseEndsAtMs) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = SauraCobaltBlue,
                contentColor = Color.White,
                modifier = Modifier.testTag("study_create_room_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Study Room")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("study_groups_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("study_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Column {
                            Text(
                                text = "SauraTV Study Lounge",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Co-study Pomodoro sprints, shared lecture notes & MIT / NPTEL / NASA+",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("study_new_room_btn")
                    ) {
                        Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Room")
                    }
                }
            }

            item {
                val subjects = listOf("All", "MIT CS", "NPTEL Engineering", "Film Craft", "Science")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subjects) { subject ->
                        FilterChip(
                            selected = selectedSubject == subject,
                            onClick = { selectedSubject = subject },
                            label = { Text(subject) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SauraCobaltBlue,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("study_subject_${subject.lowercase().replace(" ", "_")}")
                        )
                    }
                }
            }

            if (filteredRooms.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filteredRooms, key = { "room_tab_${it.id}" }) { room ->
                            val active = room.id == selectedRoom?.id
                            FilterChip(
                                selected = active,
                                onClick = { onSelectStudyGroup(room.id) },
                                label = { Text("${room.title} (${room.memberCount})") },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("select_study_room_${room.id}")
                            )
                        }
                    }
                }
            }

            selectedRoom?.let { room ->
                val remainingSec = ((room.phaseEndsAtMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
                val mm = remainingSec / 60
                val ss = remainingSec % 60
                val timerText = "%02d:%02d".format(mm, ss)

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_study_room_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, SauraSkyCyan.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (room.phase == StudyFocusPhase.FOCUS) SauraCobaltBlue else VerifiedEmerald
                                ) {
                                    Text(
                                        text = "${room.phase.label} • ${room.subjectArea}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "${room.memberCount} learners",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VerifiedEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = room.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (!room.description.isNullOrBlank()) {
                                Text(
                                    text = room.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Timer, contentDescription = null, tint = SauraSkyCyan, modifier = Modifier.size(28.dp))
                                    Text(
                                        text = timerText,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SauraSkyCyan
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onTogglePomodoroPhase(room) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("toggle_pomodoro_btn")
                                    ) {
                                        Text(if (room.phase == StudyFocusPhase.FOCUS) "Switch to Break" else "Start Focus")
                                    }
                                    val linkedLecture = state.openStudyCourses.firstOrNull {
                                        it.channel.id == room.activeStreamId
                                    }?.channel ?: state.openStudyCourses.firstOrNull()?.channel
                                    if (linkedLecture != null) {
                                        Button(
                                            onClick = { onPlayCourse(linkedLecture) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SauraCobaltBlue,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("study_play_lecture_btn")
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Lecture")
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = goalInput,
                                    onValueChange = { goalInput = it },
                                    label = { Text("Today's Session Goal") },
                                    placeholder = { Text("Finish 2 lectures & 3 proofs") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("study_goal_input")
                                )
                                Checkbox(
                                    checked = goalCompleted,
                                    onCheckedChange = {
                                        goalCompleted = it
                                        onJoinOrUpdateGoal(room, goalInput.ifBlank { "Complete focus block" }, it)
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                                Button(
                                    onClick = {
                                        onJoinOrUpdateGoal(room, goalInput.ifBlank { "Finish focus block" }, goalCompleted)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("study_checkin_btn")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }

                            if (state.activeStudyMembers.isNotEmpty()) {
                                Text("Active Check-Ins", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                state.activeStudyMembers.take(5).forEach { member ->
                                    Text(
                                        text = "${if (member.goalCompleted) "✓" else "•"} ${member.displayName}: ${member.goalText.ifBlank { "Focusing" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (member.goalCompleted) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Timestamped Study Notes (${state.activeStudyNotes.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = noteTimeInput,
                                    onValueChange = { noteTimeInput = it },
                                    label = { Text("Time") },
                                    singleLine = true,
                                    modifier = Modifier.width(86.dp)
                                )
                                OutlinedTextField(
                                    value = noteBodyInput,
                                    onValueChange = { noteBodyInput = it },
                                    label = { Text("Share insight or formula...") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("study_note_input")
                                )
                                IconButton(
                                    onClick = {
                                        if (noteBodyInput.isNotBlank()) {
                                            onPostStudyNote(room, noteTimeInput, noteBodyInput)
                                            noteBodyInput = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("study_post_note_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post Study Note", tint = SauraSkyCyan)
                                }
                            }

                            state.activeStudyNotes.take(12).forEach { note ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Surface(shape = RoundedCornerShape(6.dp), color = SauraCobaltBlue.copy(alpha = 0.25f)) {
                                            Text(
                                                text = note.timestampLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SauraSkyCyan,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(note.authorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(note.noteText, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.openStudyCourses.isNotEmpty()) {
                item {
                    Text(
                        text = "Open University & Science Courses (${state.openStudyCourses.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(state.openStudyCourses, key = { "course_${it.channel.id}" }) { item ->
                    val ch = item.channel
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPlayCourse(ch) }
                            .testTag("study_course_${ch.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(128.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                ChannelMediaArtwork(
                                    logoUrl = ch.logoUrl,
                                    streamUrl = ch.streamUrl,
                                    fallbackRes = genreBackdropRes(ch),
                                    contentDescription = ch.name,
                                    aspectClass = MediaAspectClass.WIDESCREEN_16_9,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.School, contentDescription = null, tint = SauraSkyCyan, modifier = Modifier.size(14.dp))
                                    Text(ch.sourceOrigin, style = MaterialTheme.typography.labelSmall, color = SauraSkyCyan, maxLines = 1)
                                }
                                Text(ch.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(ch.durationLabel.ifBlank { "Open Lecture" }, style = MaterialTheme.typography.labelSmall, color = WarningAmber)
                            }
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play Lecture", tint = SauraSkyCyan)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var roomTitle by remember { mutableStateOf("") }
        var roomSubject by remember { mutableStateOf("MIT CS") }
        var roomDesc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Public Study Room") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = roomTitle,
                        onValueChange = { roomTitle = it },
                        label = { Text("Room Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = roomSubject,
                        onValueChange = { roomSubject = it },
                        label = { Text("Subject (MIT CS / NPTEL / Science)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = roomDesc,
                        onValueChange = { roomDesc = it },
                        label = { Text("Goal or Lecture Topic") },
                        maxLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val firstLecture = state.openStudyCourses.firstOrNull()?.channel
                        onCreateStudyGroup(
                            roomTitle,
                            roomSubject,
                            roomDesc,
                            firstLecture?.id,
                            firstLecture?.name,
                            25,
                            5
                        )
                        showCreateDialog = false
                    },
                    enabled = roomTitle.isNotBlank()
                ) {
                    Text("Launch Room")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
