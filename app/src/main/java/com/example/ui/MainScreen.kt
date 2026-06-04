package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.QuizQuestion
import com.example.data.StudyUnit
import com.example.data.database.BookmarkEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel, modifier: Modifier = Modifier) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = "School Icon",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column {
                            Text(
                                text = "গণিত ও বিজ্ঞান সহায়িকা",
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Class 6 - 10 Support Hub",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                ),
                actions = {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Text(
                            text = if (bookmarks.isEmpty()) "০" else bookmarks.size.toString() + " সংরক্ষিত",
                            modifier = Modifier.padding(4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.testTag("app_navigation_bar"),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
            ) {
                NavigationBarItem(
                    selected = currentScreen is Screen.ResourceHub,
                    onClick = { viewModel.navigateTo(Screen.ResourceHub) },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = "Resource Hub") },
                    label = { Text("পাঠ সহায়িকা", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("nav_hub_item")
                )
                NavigationBarItem(
                    selected = currentScreen is Screen.AiTutor,
                    onClick = { viewModel.navigateTo(Screen.AiTutor) },
                    icon = { Icon(Icons.Default.Psychology, contentDescription = "AI Tutor") },
                    label = { Text("এআই শিক্ষক", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("nav_tutor_item")
                )
                NavigationBarItem(
                    selected = currentScreen is Screen.Quiz,
                    onClick = { viewModel.navigateTo(Screen.Quiz) },
                    icon = { Icon(Icons.Default.Quiz, contentDescription = "Practice Quiz") },
                    label = { Text("কুইজ খেলুন", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("nav_quiz_item")
                )
                NavigationBarItem(
                    selected = currentScreen is Screen.Bookmarks,
                    onClick = { viewModel.navigateTo(Screen.Bookmarks) },
                    icon = { Icon(Icons.Default.Bookmarks, contentDescription = "Bookmarks") },
                    label = { Text("সংরক্ষিত", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("nav_bookmarks_item")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentScreen) {
                is Screen.ResourceHub -> ResourceHubScreen(viewModel)
                is Screen.AiTutor -> AiTutorScreen(viewModel)
                is Screen.Quiz -> QuizScreen(viewModel)
                is Screen.Bookmarks -> BookmarksScreen(viewModel)
            }
        }
    }
}

// ============================================
// SCREEN 1: RESOURCE HUB SCREEN (পাঠ সহায়িকা)
// ============================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResourceHubScreen(viewModel: MainViewModel) {
    val selectedClass by viewModel.selectedClass.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filteredUnits by viewModel.filteredStudyUnits.collectAsStateWithLifecycle()

    var activeDetailUnit by remember { mutableStateOf<StudyUnit?>(null) }

    val classes = listOf("৬ষ্ঠ শ্রেণী", "৭ম শ্রেণী", "৮ম শ্রেণী", "৯ম-১০ম শ্রেণী")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.changeSearchQuery(it) },
            placeholder = { Text("অধ্যায়, সূত্র বা টপিক খুঁজুন...", fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search Icon") },
            trailingIcon = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { viewModel.changeSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hub_search_input"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            shape = RoundedCornerShape(12.dp)
        )

        // Horizontal Class Selector
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "শ্রেণী নির্বাচন করুন:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(classes) { item ->
                    val isSelected = item == selectedClass
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectClass(item) },
                        label = { Text(item, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("class_chip_${item.replace(" ", "_")}")
                    )
                }
            }
        }

        // Subject Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { viewModel.selectSubject("গণিত") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedSubject == "গণিত") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selectedSubject == "গণিত") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("subject_math_button")
            ) {
                Icon(Icons.Default.Calculate, contentDescription = "Math Icon")
                Spacer(modifier = Modifier.width(6.dp))
                Text("গণিত (Math)", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = { viewModel.selectSubject("বিজ্ঞান") },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedSubject == "বিজ্ঞান") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (selectedSubject == "বিজ্ঞান") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("subject_science_button")
            ) {
                Icon(Icons.Default.Science, contentDescription = "Science Icon")
                Spacer(modifier = Modifier.width(6.dp))
                Text("বিজ্ঞান (Science)", fontWeight = FontWeight.Bold)
            }
        }

        Divider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)

        // Contents List
        if (filteredUnits.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.LibraryBooks, 
                        contentDescription = "Empty", 
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                        modifier = Modifier.size(54.dp)
                    )
                    Text(
                        text = "কোনো পাঠ্য উপাদান খুঁজে পাওয়া যায়নি!",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredUnits) { unit ->
                    LessonCard(
                        studyUnit = unit,
                        onClick = { activeDetailUnit = unit }
                    )
                }
            }
        }
    }

    // Modal detailed view
    activeDetailUnit?.let { unit ->
        LessonDetailsDialog(
            studyUnit = unit,
            viewModel = viewModel,
            onDismiss = { activeDetailUnit = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LessonCard(studyUnit: StudyUnit, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("lesson_card_${studyUnit.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = studyUnit.chapter,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = studyUnit.classLevel,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = studyUnit.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = studyUnit.intro,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "বিস্তারিত ট্যাপ করুন ➔",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun LessonDetailsDialog(
    studyUnit: StudyUnit,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val isSaved by viewModel.isBookmarked(studyUnit.title, studyUnit.details).collectAsStateWithLifecycle()

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = studyUnit.classLevel + " • " + studyUnit.subject,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = studyUnit.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row {
                        IconButton(onClick = {
                            viewModel.toggleBookmark(
                                BookmarkEntity(
                                    title = studyUnit.title,
                                    category = studyUnit.subject,
                                    classLevel = studyUnit.classLevel,
                                    content = studyUnit.details
                                )
                            )
                        }) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Save Lesson",
                                tint = if (isSaved) Color(0xFFFFC107) else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Scrollable Body
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(
                            text = "অধ্যায়:",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = studyUnit.chapter,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (studyUnit.formulasOrLaws.isNotEmpty()) {
                        item {
                            Text(
                                text = "মৌলিক সূত্র / নিয়মাবলী:",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondaryContainer)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    studyUnit.formulasOrLaws.forEach { formula ->
                                        Row(
                                            modifier = Modifier.padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = "• ",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = formula,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "বিস্তারিত বিষয়বস্তু:",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = studyUnit.details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 22.sp
                        )
                    }

                    if (studyUnit.example.isNotEmpty()) {
                        item {
                            Text(
                                text = "গাণিতিক / বাস্তব উদাহরণ:",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = studyUnit.example,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp),
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }

                // Bottom Footer actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("বন্ধ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


// ============================================
// SCREEN 2: AI TUTOR SCREEN (এআই শিক্ষক)
// ============================================
@Composable
fun AiTutorScreen(viewModel: MainViewModel) {
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val isTutorLoading by viewModel.isTutorLoading.collectAsStateWithLifecycle()
    val tutorError by viewModel.tutorError.collectAsStateWithLifecycle()
    
    var textInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    // Proposed/recommend prompts for students to click easily
    val proposedPrompts = listOf(
        "সালোকসংশ্লেষণ সহজে বুঝিয়ে দাও 🍃",
        "সমকোণী ত্রিভুজের পিথাগোরাসের সূত্রটি কী? 📐",
        "নিউটনের গতির ৩য় সূত্র কীভাবে কাজ করে? 🚀",
        "লসাগু ও গসাগুর মূল পার্থক্য কী? 🔢"
    )

    // Auto-scroll chat to latest message
    LaunchedEffect(chatHistory.size) {
        if (chatHistory.isNotEmpty()) {
            listState.animateScrollToItem(chatHistory.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // AI Header & Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Psychology, 
                    contentDescription = "AI Head", 
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "এআই সহায়িকা শিক্ষক (Gemini 3.5)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            TextButton(
                onClick = { viewModel.clearChat() },
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Clear Chat", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("মুছে দিন", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Horizontal scrolling Quick Prompt options
        if (chatHistory.size <= 1 && !isTutorLoading) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "সহজে জিজ্ঞেস করতে কার্ডে ট্যাপ করো:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Medium
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(proposedPrompts) { prompt ->
                        Card(
                            modifier = Modifier
                                .widthIn(max = 240.dp)
                                .clickable { viewModel.askTutor(prompt) }
                                .testTag("quick_prompt_${prompt.take(5)}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = prompt,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(10.dp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Chat conversations column
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f), shape = RoundedCornerShape(12.dp))
                .padding(10.dp)
                .testTag("chat_messages_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(chatHistory, key = { it.id }) { msg ->
                ChatBubble(message = msg, viewModel = viewModel)
            }

            if (isTutorLoading) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "এআই শিক্ষক সমাধান লিখছেন...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // Connection/Model Error warning
        tutorError?.let { err ->
            Text(
                text = err,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                textAlign = TextAlign.Center
            )
        }

        // Chat Input Area
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("গাণিতিক সমীকরণ বা প্রশ্ন জিজ্ঞাসা করুন...", fontSize = 14.sp) },
                singleLine = false,
                maxLines = 3,
                keyboardOptions = KeyboardOptions.Default.copy(
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (textInput.isNotBlank()) {
                            viewModel.askTutor(textInput)
                            textInput = ""
                            focusManager.clearFocus()
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                shape = RoundedCornerShape(12.dp)
            )

            FloatingActionButton(
                onClick = {
                    if (textInput.isNotBlank()) {
                        viewModel.askTutor(textInput)
                        textInput = ""
                        focusManager.clearFocus()
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send Ask"
                )
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage, viewModel: MainViewModel) {
    val isUser = message.isUser
    val bubbleColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
    val textColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    val alignment = if (isUser) Alignment.End else Alignment.Start

    var bookmarked by remember { mutableStateOf(false) }
    val isSavedState by viewModel.isBookmarked(
        title = if (isUser) "আমার প্রশ্ন" else "এআই শিক্ষকের উত্তর",
        content = message.text
    ).collectAsStateWithLifecycle()

    LaunchedEffect(isSavedState) {
        bookmarked = isSavedState
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 12.dp,
                        topEnd = 12.dp,
                        bottomStart = if (isUser) 12.dp else 2.dp,
                        bottomEnd = if (isUser) 2.dp else 12.dp
                    )
                )
                .background(bubbleColor)
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Header (Teacher Label and Save toggle button)
                if (!isUser) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "👨‍🏫 এআই শিক্ষক",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = {
                                viewModel.toggleBookmark(
                                    BookmarkEntity(
                                        title = "এআই শিক্ষকের উত্তর",
                                        category = "এআই সহায়িকা",
                                        classLevel = "ক্লাস সহায়িকা",
                                        content = message.text
                                    )
                                )
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (bookmarked) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = "Save Answer",
                                tint = if (bookmarked) Color(0xFFFFC107) else MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    lineHeight = 21.sp
                )
            }
        }
    }
}


// ============================================
// SCREEN 3: PRACTICE QUIZ SCREEN (কুইজ ও অনুশীলন)
// ============================================
@Composable
fun QuizScreen(viewModel: MainViewModel) {
    val activeQList by viewModel.activeQuestions.collectAsStateWithLifecycle()
    val currentIndex by viewModel.currentQuizIndex.collectAsStateWithLifecycle()
    val selectedOptionIndex by viewModel.selectedOptionIndex.collectAsStateWithLifecycle()
    val isSubmitted by viewModel.isOptionSubmitted.collectAsStateWithLifecycle()
    val totalScore by viewModel.score.collectAsStateWithLifecycle()
    val isAiLoading by viewModel.isAiQuizGenerating.collectAsStateWithLifecycle()
    val selectedClass by viewModel.selectedClass.collectAsStateWithLifecycle()
    val selectedSubject by viewModel.selectedSubject.collectAsStateWithLifecycle()

    var customTopicTerm by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // AI Generator section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "🤖 এআই ডাইনামিক কুইজ জেনারেটর (Class 6 - 10)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "আপনার যেকোনো অধ্যায় বা বিষয়ের নাম লিখে দিন, এআই ৫টি MCQ প্রশ্ন বানিয়ে দেবে!",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customTopicTerm,
                        onValueChange = { customTopicTerm = it },
                        placeholder = { Text("টপিক লিখুন (যেমন: অপটিক্স বা লসাগু)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("ai_quiz_topic_input"),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Button(
                        onClick = {
                            if (customTopicTerm.isNotBlank()) {
                                viewModel.generateAiQuiz(customTopicTerm)
                                focusManager.clearFocus()
                            }
                        },
                        enabled = !isAiLoading && customTopicTerm.isNotBlank(),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("ai_quiz_generate_button")
                    ) {
                        if (isAiLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Text("মজাদার কুইজ বানান", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Quiz Active Body
        if (activeQList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("প্রশ্ন লোড হচ্ছে...")
            }
        } else if (currentIndex >= activeQList.size) {
            // Summary screen
            QuizSummaryView(
                score = totalScore,
                totalQuestions = activeQList.size,
                selectedClass = selectedClass,
                selectedSubject = selectedSubject,
                onRestart = { viewModel.resetLocalQuiz() }
            )
        } else {
            // Normal quiz item
            val currentQuestion = activeQList[currentIndex]

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header progress
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "প্রশ্ন ${currentIndex + 1}/${activeQList.size} (${selectedClass} - ${selectedSubject})",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "স্কোর: $totalScore",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp
                    )
                }

                LinearProgressIndicator(
                    progress = { (currentIndex + 1).toFloat() / activeQList.size.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary
                )

                // Question Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = currentQuestion.question,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp
                    )
                }

                // Options List
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currentQuestion.options.forEachIndexed { i, option ->
                        val isOptionSel = selectedOptionIndex == i
                        val optionContainerColor = when {
                            isSubmitted && i == currentQuestion.correctIndex -> Color(0xFFD4EDDA) // Green (Correct)
                            isSubmitted && isOptionSel && i != currentQuestion.correctIndex -> Color(0xFFF8D7DA) // Red (Incorrect)
                            isOptionSel -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f) // Chosen Border high
                            else -> MaterialTheme.colorScheme.surface
                        }

                        val optionTextColor = when {
                            isSubmitted && (i == currentQuestion.correctIndex || (isOptionSel && i != currentQuestion.correctIndex)) -> Color.Black
                            isOptionSel -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        val prefix = when (i) {
                            0 -> "ক. "
                            1 -> "খ. "
                            2 -> "গ. "
                            else -> "ঘ. "
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(enabled = !isSubmitted) { viewModel.selectQuizOption(i) }
                                .testTag("quiz_option_$i"),
                            colors = CardDefaults.cardColors(containerColor = optionContainerColor),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (isOptionSel) 2.dp else 1.dp,
                                color = if (isOptionSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = prefix + option,
                                    fontSize = 15.sp,
                                    fontFamily = FontFamily.SansSerif,
                                    color = optionTextColor,
                                    fontWeight = if (isOptionSel) FontWeight.Bold else FontWeight.Normal
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                if (isSubmitted && i == currentQuestion.correctIndex) {
                                    Icon(Icons.Default.CheckCircle, "Correct Option", tint = Color(0xFF28A745))
                                } else if (isSubmitted && isOptionSel && i != currentQuestion.correctIndex) {
                                    Icon(Icons.Default.Cancel, "Incorrect Option", tint = Color(0xFFDC3545))
                                }
                            }
                        }
                    }
                }

                // Explanations Card
                AnimatedVisibility(
                    visible = isSubmitted,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "💡 সহজ ব্যাখ্যা:",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentQuestion.explanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                // Submit/Next Actions row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    if (!isSubmitted) {
                        Button(
                            onClick = { viewModel.submitQuizOption() },
                            enabled = selectedOptionIndex != null,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("quiz_submit_button")
                        ) {
                            Text("সঠিকতা যাচাই করুন ➔", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { viewModel.nextQuizQuestion() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("quiz_next_button")
                        ) {
                            val btnLabel = if (currentIndex == activeQList.size - 1) "ফলাফল দেখুন" else "পরবর্তী প্রশ্ন"
                            Text(btnLabel, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuizSummaryView(
    score: Int,
    totalQuestions: Int,
    selectedClass: String,
    selectedSubject: String,
    onRestart: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "Trophy icon",
                tint = Color(0xFFFFC107),
                modifier = Modifier.size(64.dp)
            )

            Text(
                text = "অনুশীলন সম্পন্ন!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "${selectedClass} • ${selectedSubject}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$score",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = " / $totalQuestions",
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            val performanceText = when {
                score == totalQuestions -> "অসাধারণ! সব প্রশ্নই সঠিক হয়েছে। তোমার প্রস্তুতি শতভাগ নির্ভরযোগ্য! 🎉"
                score >= totalQuestions / 2 -> "চমৎকার চেষ্টা! আর একটু সূত্রগুলো রিভিশন দিলে তুমি সব পারবে! 👍"
                else -> "কোনো চিন্তার কারণ নেই! আরেকবার পাঠ সহায়িকা এবং এআই শিক্ষকের সাহায্য নিয়ে আবার চেষ্টা করো! 😊"
            }

            Text(
                text = performanceText,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Button(
                onClick = onRestart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("quiz_restart_button"),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("আবার কুইজ খেলুন ↺", fontWeight = FontWeight.Bold)
            }
        }
    }
}


// ============================================
// SCREEN 4: BOOKMARKS SCREEN (সংরক্ষিত তালিকা)
// ============================================
@Composable
fun BookmarksScreen(viewModel: MainViewModel) {
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    var expandedBookmarkId by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Bookmarks, 
                contentDescription = "Bookmarks icon", 
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "সংরক্ষিত সূত্র ও তথ্যাবলী",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Divider(modifier = Modifier.padding(bottom = 4.dp))

        if (bookmarks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.StarOutline,
                        contentDescription = "Empty Bookmarks",
                        tint = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "সংরক্ষিত তালিকায় কিছু নেই!",
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "শিক্ষক বা সহায়িকা থেকে গুরুত্বপূর্ণ সূত্র বা তথ্য স্টার চিহ্নে ট্যাপ করে অফলাইন পড়াশোনার জন্য সেভ করে রাখুন।",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("bookmarks_list"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(bookmarks) { bmk ->
                    val isExpanded = expandedBookmarkId == bmk.id
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expandedBookmarkId = if (isExpanded) null else bmk.id
                            }
                            .testTag("bookmark_card_${bmk.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val icon = if (bmk.category == "গণিত") Icons.Default.Calculate else if (bmk.category == "বিজ্ঞান") Icons.Default.Science else Icons.Default.Psychology
                                    Icon(icon, "Category Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = bmk.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 180.dp)
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = bmk.classLevel,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteBookmark(bmk.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Bookmark",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = bmk.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 20.sp
                            )

                            if (!isExpanded) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Text(
                                        text = "পুরোটি দেখতে ট্যাপ করুন ↓",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
