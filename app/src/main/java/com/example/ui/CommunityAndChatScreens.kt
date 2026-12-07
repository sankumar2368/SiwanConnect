package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*

@Composable
fun CommunityFeedScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    posts: List<CommunityPost>
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var sortByPopular by remember { mutableStateOf(false) }
    var showCreatePostDialog by remember { mutableStateOf(false) }
    var postCategory by remember { mutableStateOf("Local News") }
    var postContent by remember { mutableStateOf("") }
    var markOfficial by remember { mutableStateOf(false) }
    var pinPost by remember { mutableStateOf(false) }
    var commentTargetPost by remember { mutableStateOf<CommunityPost?>(null) }
    var commentText by remember { mutableStateOf("") }

    val filteredPosts = remember(posts, selectedCategory, sortByPopular) {
        val catFiltered = posts.filter {
            selectedCategory == "All" || it.category.equals(selectedCategory, ignoreCase = true)
        }
        if (sortByPopular) {
            catFiltered.sortedByDescending { it.likesCount }
        } else {
            catFiltered
        }
    }

    if (showCreatePostDialog) {
        AlertDialog(
            onDismissRequest = { showCreatePostDialog = false },
            title = { Text(AppStrings.tr(lang, "Publish to Village Chaupal", "चौपाल पर नई पोस्ट लिखें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        POST_CATEGORIES.drop(1).forEach { cat ->
                            FilterChip(
                                selected = postCategory == cat,
                                onClick = { postCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = postContent,
                        onValueChange = { postContent = it },
                        label = { Text("Share local news, farming tip, event, or question...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (viewModel.isModeratorOrAdmin()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = markOfficial, onCheckedChange = { markOfficial = it })
                            Text("Official Verified Announcement")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = pinPost, onCheckedChange = { pinPost = it })
                            Text("Pin to top of feed")
                        }
                    } else {
                        Text(
                            text = "Label Policy: Community posts are clearly marked as 'Community Submitted' and never presented as official verified news without admin verification.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (postContent.isNotBlank()) {
                            viewModel.createCommunityPost(postCategory, postContent, markOfficial, pinPost)
                            postContent = ""
                            showCreatePostDialog = false
                        }
                    }
                ) {
                    Text(AppStrings.tr(lang, "Publish", "प्रकाशित करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePostDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (commentTargetPost != null) {
        AlertDialog(
            onDismissRequest = { commentTargetPost = null },
            title = { Text("Add Comment") },
            text = {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = { Text("Write a respectful reply...") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            viewModel.addPostComment(commentTargetPost!!, commentText)
                            commentText = ""
                            commentTargetPost = null
                        }
                    }
                ) {
                    Text("Post Reply")
                }
            },
            dismissButton = {
                TextButton(onClick = { commentTargetPost = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = AppStrings.tr(lang, "Village Chaupal & Social Feed", "ग्राम चौपाल और समुदाय"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = AppStrings.tr(lang, "Official notices & community updates clearly distinguished", "आधिकारिक घोषणाएं और ग्रामीणों की पोस्ट"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreatePostDialog = true },
                    modifier = Modifier.testTag("create_post_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "New Post", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(AppStrings.tr(lang, "Post", "लिखें"))
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                POST_CATEGORIES.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { sortByPopular = false },
                    label = { Text(if (!sortByPopular) "✓ Latest First" else "Latest First") }
                )
                AssistChip(
                    onClick = { sortByPopular = true },
                    label = { Text(if (sortByPopular) "✓ Popular First" else "Popular First") }
                )
            }
        }

        items(filteredPosts, key = { it.id }) { post ->
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${post.village} • ${post.category} • ${IndianFormatters.formatDateIst(post.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (post.officialAnnouncement) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (post.officialAnnouncement) {
                                    "✓ ADMIN VERIFIED"
                                } else {
                                    "COMMUNITY SUBMITTED"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (post.officialAnnouncement) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = post.content,
                        style = MaterialTheme.typography.bodyLarge
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(onClick = { viewModel.likeCommunityPost(post) }) {
                                Icon(Icons.Default.ThumbUpOffAlt, contentDescription = "Like", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${post.likesCount}")
                            }
                            TextButton(onClick = { commentTargetPost = post }) {
                                Icon(Icons.Default.Comment, contentDescription = "Comment", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${post.commentsCount}")
                            }
                        }

                        Row {
                            if (post.authorId == viewModel.currentUserId && !post.sampleRecord) {
                                IconButton(onClick = { viewModel.deleteCommunityPost(post) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Own Post")
                                }
                            }
                            IconButton(
                                onClick = {
                                    viewModel.submitCivicOrContentReport(
                                        reportType = "content_report",
                                        targetType = "post",
                                        targetId = post.id,
                                        category = "Misinformation / Spam",
                                        description = "Reported post by ${post.authorName}: ${post.content.take(80)}",
                                        locationText = post.village
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Flag, contentDescription = "Report Post")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TextChatsScreen(
    viewModel: SiwanViewModel,
    lang: AppLanguage,
    threads: List<ChatThread>,
    activeThread: ChatThread?
) {
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var groupName by remember { mutableStateOf("") }
    var groupDesc by remember { mutableStateOf("") }
    var publicGroup by remember { mutableStateOf(true) }
    var messageInput by remember { mutableStateOf("") }

    if (showCreateGroupDialog) {
        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text(AppStrings.tr(lang, "Create Village Text Chat Group", "नया ग्राम चैट समूह बनाएं")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = groupName,
                        onValueChange = { groupName = it },
                        label = { Text("Group Name (e.g., Dhobwaliya Kisan Group)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it },
                        label = { Text("Purpose / Description") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = publicGroup, onCheckedChange = { publicGroup = it })
                        Text("Public Village Group (Anyone in village can join)")
                    }
                    Text(
                        text = "Policy: Text-only messaging. Voice/video calls and media file attachments are disabled for low-bandwidth safety.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (groupName.isNotBlank()) {
                            viewModel.createNewChatGroup(groupName, groupDesc, publicGroup)
                            groupName = ""
                            groupDesc = ""
                            showCreateGroupDialog = false
                        }
                    }
                ) {
                    Text("Create Group")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (activeThread != null) {
        val messages by remember(activeThread.id) {
            viewModel.observeMessagesForThread(activeThread.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { viewModel.openChatThread(null) }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back to Chats")
                        }
                        Column {
                            Text(
                                text = activeThread.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${activeThread.village} • ${activeThread.memberUids.size} members • Text-Only Chat",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            viewModel.submitCivicOrContentReport(
                                reportType = "content_report",
                                targetType = "chat_group",
                                targetId = activeThread.id,
                                category = "Harassment / Spam",
                                description = "Reported chat thread ${activeThread.name}",
                                locationText = activeThread.village
                            )
                        }
                    ) {
                        Icon(Icons.Default.ReportProblem, contentDescription = "Report Group")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = "No text messages yet. Say Pranam to start the conversation!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == viewModel.currentUserId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (isMine) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "${msg.senderName} • ${IndianFormatters.formatDateIst(msg.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageInput,
                    onValueChange = { messageInput = it },
                    placeholder = { Text("Write text-only message...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (messageInput.isNotBlank()) {
                            viewModel.sendChatMessage(activeThread, messageInput)
                            messageInput = ""
                        }
                    },
                    modifier = Modifier.height(52.dp)
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.tr(lang, "Village Text Chats & Groups", "ग्राम टेक्स्ट चैट और समूह"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Text-only messaging • Participant-isolated Firestore security rules",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateGroupDialog = true },
                    modifier = Modifier.testTag("create_chat_group_button")
                ) {
                    Icon(Icons.Default.GroupAdd, contentDescription = "New Group", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Group")
                }
            }
        }

        if (threads.isEmpty()) {
            item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "No chat groups created yet. Tap 'New Group' above to start a Dhobwaliya Kisan Group, Shopkeeper Group, or Youth Discussion.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        items(threads, key = { it.id }) { thread ->
            val isMember = viewModel.currentUserId in thread.memberUids
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.joinAndOpenChatThread(thread) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = thread.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (thread.description.isNotBlank()) {
                            Text(
                                text = thread.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Last: ${thread.lastMessageText}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FilledTonalButton(onClick = { viewModel.joinAndOpenChatThread(thread) }) {
                        Text(if (isMember) "Open Chat" else "Join & Chat")
                    }
                }
            }
        }
    }
}
