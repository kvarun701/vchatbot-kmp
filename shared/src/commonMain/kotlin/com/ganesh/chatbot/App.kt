package com.ganesh.chatbot

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// High-fidelity modern palette
val DarkSlate900 = Color(0xFF0B0F19)
val DarkSlate800 = Color(0xFF161E2E)
val DarkSlate700 = Color(0xFF243048)
val NeonCyan = Color(0xFF00F5D4)
val NeonBlue = Color(0xFF00BBF9)
val SoftWhite = Color(0xFFF8FAFC)
val GreyText = Color(0xFF94A3B8)
val GreenAccent = Color(0xFF10B981)
val RedAccent = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    MaterialTheme(
        colorScheme = darkColorScheme(
            background = DarkSlate900,
            surface = DarkSlate800,
            primary = NeonCyan,
            secondary = NeonBlue,
            onBackground = SoftWhite,
            onSurface = SoftWhite
        )
    ) {
        val coroutineScope = rememberCoroutineScope()
        
        // Configuration State
        var apiBaseUrl by remember { mutableStateOf("http://localhost:8080") }
        var activeSessionId by remember { mutableStateOf("postman-test-session") }
        var sessions by remember { mutableStateOf(listOf("postman-test-session", "customer-support-session", "technical-qa")) }
        
        // Active Chat State
        var chatMessages by remember { mutableStateOf(listOf<ChatMessage>()) }
        var chatInputMessage by remember { mutableStateOf("") }
        var isChatLoading by remember { mutableStateOf(false) }
        var chatError by remember { mutableStateOf<String?>(null) }
        
        // Knowledge Base State
        var ingestTitle by remember { mutableStateOf("") }
        var ingestContent by remember { mutableStateOf("") }
        var chunks by remember { mutableStateOf(listOf<DocumentChunk>()) }
        var isIngestLoading by remember { mutableStateOf(false) }
        var isChunksLoading by remember { mutableStateOf(false) }
        var ingestError by remember { mutableStateOf<String?>(null) }
        var ingestSuccess by remember { mutableStateOf<String?>(null) }
        
        // Service initialization
        val chatbotService = remember(apiBaseUrl) { ChatbotService(apiBaseUrl) }
        var connectionStatus by remember { mutableStateOf("Checking...") }
        var activeTab by remember { mutableStateOf(0) } // 0: Chat, 1: Knowledge Base
        
        // Mobile layout sidebar collapse state
        var isSidebarOpenMobile by remember { mutableStateOf(false) }

        // Test connection & load initial chunks
        fun refreshChunks() {
            coroutineScope.launch {
                isChunksLoading = true
                chatbotService.fetchChunks()
                    .onSuccess {
                        chunks = it
                        connectionStatus = "Connected"
                        isChunksLoading = false
                    }
                    .onFailure {
                        connectionStatus = "Disconnected"
                        isChunksLoading = false
                    }
            }
        }

        // Fetch Chat History
        fun refreshChatHistory() {
            coroutineScope.launch {
                isChatLoading = true
                chatError = null
                chatbotService.fetchHistory(activeSessionId)
                    .onSuccess {
                        chatMessages = it
                        isChatLoading = false
                    }
                    .onFailure {
                        chatError = "Failed to load chat history: ${it.message}"
                        isChatLoading = false
                    }
            }
        }

        // Initial setup
        LaunchedEffect(apiBaseUrl) {
            refreshChunks()
        }

        LaunchedEffect(activeSessionId, apiBaseUrl) {
            refreshChatHistory()
        }

        // Screen responsiveness detection using BoxWithConstraints
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkSlate900)
        ) {
            val isWideScreen = maxWidth >= 768.dp
            val sidebarWidth = 280.dp

            Row(modifier = Modifier.fillMaxSize()) {
                // Sidebar - Always visible on wide screens, slideable drawer on mobile
                if (isWideScreen) {
                    SidebarContent(
                        apiBaseUrl = apiBaseUrl,
                        onApiBaseUrlChange = { apiBaseUrl = it },
                        activeSessionId = activeSessionId,
                        onActiveSessionChange = { activeSessionId = it },
                        sessions = sessions,
                        onAddSession = {
                            if (it.isNotBlank() && !sessions.contains(it)) {
                                sessions = sessions + it
                                activeSessionId = it
                            }
                        },
                        connectionStatus = connectionStatus,
                        onRefreshConnection = { refreshChunks() },
                        modifier = Modifier
                            .width(sidebarWidth)
                            .fillMaxHeight()
                            .background(DarkSlate800)
                    )
                    VerticalDivider(color = DarkSlate700, modifier = Modifier.fillMaxHeight())
                }

                // Main Content Area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    // Header / Top App Bar
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (connectionStatus == "Connected") GreenAccent else RedAccent)
                                )
                                Text(
                                    text = "vChatbot",
                                    fontFamily = FontFamily.SansSerif,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                        },
                        navigationIcon = {
                            if (!isWideScreen) {
                                IconButton(onClick = { isSidebarOpenMobile = !isSidebarOpenMobile }) {
                                    Text(
                                        text = "☰",
                                        fontSize = 20.sp,
                                        color = SoftWhite
                                    )
                                }
                            }
                        },
                        actions = {
                            if (isWideScreen) {
                                // Tabs inside the Header for wide screens
                                TabRow(
                                    selectedTabIndex = activeTab,
                                    modifier = Modifier.width(320.dp),
                                    containerColor = Color.Transparent,
                                    contentColor = NeonCyan
                                ) {
                                    Tab(
                                        selected = activeTab == 0,
                                        onClick = { activeTab = 0 },
                                        text = { Text("Chat", fontWeight = FontWeight.Bold) }
                                    )
                                    Tab(
                                        selected = activeTab == 1,
                                        onClick = { activeTab = 1 },
                                        text = { Text("Knowledge Base", fontWeight = FontWeight.Bold) }
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = DarkSlate800
                        )
                    )
                    if (!isWideScreen) {
                        // Full width tabs directly below Header for mobile screens
                        TabRow(
                            selectedTabIndex = activeTab,
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = DarkSlate800,
                            contentColor = NeonCyan
                        ) {
                            Tab(
                                selected = activeTab == 0,
                                onClick = { activeTab = 0 },
                                text = { Text("Chat", fontWeight = FontWeight.Bold) }
                            )
                            Tab(
                                selected = activeTab == 1,
                                onClick = { activeTab = 1 },
                                text = { Text("Knowledge Base", fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                    HorizontalDivider(color = DarkSlate700)

                    // Tab contents
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DarkSlate900)
                    ) {
                        when (activeTab) {
                            0 -> ChatScreen(
                                activeSessionId = activeSessionId,
                                chatMessages = chatMessages,
                                chatInputMessage = chatInputMessage,
                                onChatInputMessageChange = { chatInputMessage = it },
                                isChatLoading = isChatLoading,
                                chatError = chatError,
                                onSendMessage = {
                                    if (chatInputMessage.isNotBlank()) {
                                        val messageToSend = chatInputMessage
                                        chatInputMessage = ""
                                        isChatLoading = true
                                        chatError = null
                                        
                                        // Optimistically add to UI first
                                        val tempUserMsg = ChatMessage(role = "USER", content = messageToSend)
                                        chatMessages = chatMessages + tempUserMsg

                                        coroutineScope.launch {
                                            chatbotService.queryChatbot(messageToSend, activeSessionId)
                                                .onSuccess {
                                                    // Reload full chat history to include metrics and retrieved source chunks properly
                                                    refreshChatHistory()
                                                }
                                                .onFailure { err ->
                                                    chatError = "Failed to send message: ${err.message}"
                                                    isChatLoading = false
                                                }
                                        }
                                    }
                                },
                                onDeleteHistory = {
                                    coroutineScope.launch {
                                        isChatLoading = true
                                        chatbotService.deleteHistory(activeSessionId)
                                            .onSuccess {
                                                refreshChatHistory()
                                            }
                                            .onFailure { err ->
                                                chatError = "Failed to clear history: ${err.message}"
                                                isChatLoading = false
                                            }
                                    }
                                }
                            )
                            1 -> KnowledgeBaseScreen(
                                ingestTitle = ingestTitle,
                                onIngestTitleChange = { ingestTitle = it },
                                ingestContent = ingestContent,
                                onIngestContentChange = { ingestContent = it },
                                isIngestLoading = isIngestLoading,
                                ingestSuccess = ingestSuccess,
                                ingestError = ingestError,
                                chunks = chunks,
                                isChunksLoading = isChunksLoading,
                                onIngestDocument = {
                                    if (ingestTitle.isNotBlank() && ingestContent.isNotBlank()) {
                                        isIngestLoading = true
                                        ingestSuccess = null
                                        ingestError = null
                                        coroutineScope.launch {
                                            chatbotService.ingestDocument(ingestTitle, ingestContent)
                                                .onSuccess { response ->
                                                    ingestSuccess = "Ingested successfully! Chunks created: ${response.chunksCreated ?: 1}"
                                                    ingestTitle = ""
                                                    ingestContent = ""
                                                    isIngestLoading = false
                                                    refreshChunks()
                                                }
                                                .onFailure { err ->
                                                    ingestError = "Ingestion failed: ${err.message}"
                                                    isIngestLoading = false
                                                }
                                        }
                                    } else {
                                        ingestError = "Please fill in both title and content."
                                    }
                                },
                                onRefreshChunks = { refreshChunks() }
                            )
                        }
                    }
                }
            }

            // Slide out sidebar drawer overlay for mobile
            if (!isWideScreen && isSidebarOpenMobile) {
                // Dimmed background click-off
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { isSidebarOpenMobile = false }
                )
                // Sidebar
                Box(
                    modifier = Modifier
                        .width(sidebarWidth)
                        .fillMaxHeight()
                        .background(DarkSlate800)
                        .align(Alignment.CenterStart)
                        .clickable(enabled = false) {} // prevent click passing
                ) {
                    SidebarContent(
                        apiBaseUrl = apiBaseUrl,
                        onApiBaseUrlChange = { apiBaseUrl = it },
                        activeSessionId = activeSessionId,
                        onActiveSessionChange = {
                            activeSessionId = it
                            isSidebarOpenMobile = false
                        },
                        sessions = sessions,
                        onAddSession = {
                            if (it.isNotBlank() && !sessions.contains(it)) {
                                sessions = sessions + it
                                activeSessionId = it
                                isSidebarOpenMobile = false
                            }
                        },
                        connectionStatus = connectionStatus,
                        onRefreshConnection = { refreshChunks() },
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { isSidebarOpenMobile = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "✕",
                            fontSize = 18.sp,
                            color = SoftWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SidebarContent(
    apiBaseUrl: String,
    onApiBaseUrlChange: (String) -> Unit,
    activeSessionId: String,
    onActiveSessionChange: (String) -> Unit,
    sessions: List<String>,
    onAddSession: (String) -> Unit,
    connectionStatus: String,
    onRefreshConnection: () -> Unit,
    modifier: Modifier = Modifier
) {
    var newSessionName by remember { mutableStateOf("") }
    val gradientAccent = Brush.horizontalGradient(listOf(NeonCyan, NeonBlue))

    Column(
        modifier = modifier
            .padding(16.dp)
    ) {
        // App Identity Brand
        Text(
            text = "⚡ VCHATBOT",
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            style = TextStyle(brush = gradientAccent),
            modifier = Modifier.padding(bottom = 24.dp)
        )

        // API Endpoint Configuration Settings
        Text(
            text = "API SERVER CONFIG",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = GreyText,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = apiBaseUrl,
            onValueChange = onApiBaseUrlChange,
            label = { Text("Base URL", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = DarkSlate700,
                focusedTextColor = SoftWhite,
                unfocusedTextColor = SoftWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        // Connection Indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSlate900, shape = RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (connectionStatus == "Connected") GreenAccent else RedAccent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = connectionStatus,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (connectionStatus == "Connected") GreenAccent else RedAccent,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onRefreshConnection,
                modifier = Modifier.size(24.dp)
            ) {
                Text(
                    text = "🔄",
                    fontSize = 12.sp,
                    color = NeonCyan
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Chat Sessions Title
        Text(
            text = "CHAT SESSIONS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = GreyText,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        // Add Session Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = newSessionName,
                onValueChange = { newSessionName = it },
                placeholder = { Text("New Session...", fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonBlue,
                    unfocusedBorderColor = DarkSlate700,
                    focusedTextColor = SoftWhite,
                    unfocusedTextColor = SoftWhite
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (newSessionName.isNotBlank()) {
                        onAddSession(newSessionName)
                        newSessionName = ""
                    }
                },
                modifier = Modifier
                    .size(40.dp)
                    .background(gradientAccent, shape = RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = "＋",
                    fontSize = 16.sp,
                    color = DarkSlate900,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Sessions List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(sessions) { session ->
                val isActive = session == activeSessionId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = if (isActive) DarkSlate700 else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isActive) NeonCyan else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { onActiveSessionChange(session) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💬",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(end = 10.dp)
                    )
                    Text(
                        text = session,
                        fontSize = 13.sp,
                        color = if (isActive) SoftWhite else GreyText,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // System Specs Footer
        Text(
            text = "Powered by KMP & RAG Flow",
            fontSize = 10.sp,
            color = GreyText.copy(alpha = 0.6f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ChatScreen(
    activeSessionId: String,
    chatMessages: List<ChatMessage>,
    chatInputMessage: String,
    onChatInputMessageChange: (String) -> Unit,
    isChatLoading: Boolean,
    chatError: String?,
    onSendMessage: () -> Unit,
    onDeleteHistory: () -> Unit
) {
    val listState = rememberLazyListState()

    // Auto-scroll to bottom of chat when new messages arrive
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Chat Header / Options Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSlate800, shape = RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ACTIVE SESSION",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonBlue
                )
                Text(
                    text = activeSessionId,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = SoftWhite
                )
            }

            IconButton(
                onClick = onDeleteHistory,
                modifier = Modifier
                    .background(Color.Red.copy(alpha = 0.15f), shape = CircleShape)
                    .size(36.dp)
            ) {
                Text(
                    text = "🗑️",
                    fontSize = 16.sp,
                    color = RedAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Error message banner
        if (chatError != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .background(Color.Red.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp))
                    .border(1.dp, color = RedAccent.copy(alpha = 0.5f), shape = RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = chatError,
                    color = RedAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Messages List View
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (chatMessages.isEmpty()) {
                // Empty Chat State Beautiful UI
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "🤖",
                        fontSize = 48.sp,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Text(
                        text = "Ask me anything about your Knowledge Base!",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = SoftWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "I'll fetch retrieved source documents dynamically to synthesize answers via RAG flow.",
                        fontSize = 12.sp,
                        color = GreyText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(320.dp)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(chatMessages) { message ->
                        val isUser = message.actualRole.uppercase() == "USER"
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                        ) {
                            // Speech bubble
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 520.dp)
                                    .background(
                                        brush = if (isUser) {
                                            Brush.horizontalGradient(listOf(NeonCyan, NeonBlue))
                                        } else {
                                            Brush.linearGradient(listOf(DarkSlate800, DarkSlate800))
                                        },
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isUser) 16.dp else 4.dp,
                                            bottomEnd = if (isUser) 4.dp else 16.dp
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isUser) Color.Transparent else DarkSlate700,
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp,
                                            topEnd = 16.dp,
                                            bottomStart = if (isUser) 16.dp else 4.dp,
                                            bottomEnd = if (isUser) 4.dp else 16.dp
                                        )
                                    )
                                    .padding(14.dp)
                            ) {
                                Text(
                                    text = message.messageText,
                                    color = if (isUser) DarkSlate900 else SoftWhite,
                                    fontSize = 14.sp,
                                    fontWeight = if (isUser) FontWeight.Medium else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            if (isChatLoading) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .background(DarkSlate800, shape = RoundedCornerShape(20.dp))
                        .border(1.dp, color = DarkSlate700, shape = RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = NeonCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "AI is thinking...",
                            fontSize = 11.sp,
                            color = GreyText
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Chat Input Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSlate800, shape = RoundedCornerShape(14.dp))
                .border(1.dp, color = DarkSlate700, shape = RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = chatInputMessage,
                onValueChange = onChatInputMessageChange,
                placeholder = { Text("Send a question to chatbot...", color = GreyText, fontSize = 14.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = SoftWhite,
                    unfocusedTextColor = SoftWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .background(Color.Transparent)
            )

            IconButton(
                onClick = onSendMessage,
                enabled = chatInputMessage.isNotBlank() && !isChatLoading,
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        brush = Brush.horizontalGradient(listOf(NeonCyan, NeonBlue)),
                        shape = CircleShape
                    )
            ) {
                Text(
                    text = "➔",
                    fontSize = 16.sp,
                    color = DarkSlate900,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun KnowledgeBaseScreen(
    ingestTitle: String,
    onIngestTitleChange: (String) -> Unit,
    ingestContent: String,
    onIngestContentChange: (String) -> Unit,
    isIngestLoading: Boolean,
    ingestSuccess: String?,
    ingestError: String?,
    chunks: List<DocumentChunk>,
    isChunksLoading: Boolean,
    onIngestDocument: () -> Unit,
    onRefreshChunks: () -> Unit
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Document Ingestion Panel (Left Panel on desktop, nested in scroll on mobile)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isDesktopSplit = maxWidth >= 600.dp

            if (isDesktopSplit) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(DarkSlate800, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, color = DarkSlate700, shape = RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        IngestForm(
                            title = ingestTitle,
                            onTitleChange = onIngestTitleChange,
                            content = ingestContent,
                            onContentChange = onIngestContentChange,
                            isLoading = isIngestLoading,
                            successMsg = ingestSuccess,
                            errorMsg = ingestError,
                            onIngestSubmit = onIngestDocument
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .background(DarkSlate800, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, color = DarkSlate700, shape = RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        ChunksList(
                            chunks = chunks,
                            isLoading = isChunksLoading,
                            onRefresh = onRefreshChunks
                        )
                    }
                }
            } else {
                // Stack vertically on mobile screen
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSlate800, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, color = DarkSlate700, shape = RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        IngestForm(
                            title = ingestTitle,
                            onTitleChange = onIngestTitleChange,
                            content = ingestContent,
                            onContentChange = onIngestContentChange,
                            isLoading = isIngestLoading,
                            successMsg = ingestSuccess,
                            errorMsg = ingestError,
                            onIngestSubmit = onIngestDocument
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(480.dp) // Fixed height constraints on mobile scroll container
                            .background(DarkSlate800, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, color = DarkSlate700, shape = RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        ChunksList(
                            chunks = chunks,
                            isLoading = isChunksLoading,
                            onRefresh = onRefreshChunks
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IngestForm(
    title: String,
    onTitleChange: (String) -> Unit,
    content: String,
    onContentChange: (String) -> Unit,
    isLoading: Boolean,
    successMsg: String?,
    errorMsg: String?,
    onIngestSubmit: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "INGEST KNOWLEDGE",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = NeonCyan,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            text = "Upload content to the vector database so the RAG model can retrieve it.",
            fontSize = 11.sp,
            color = GreyText,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        OutlinedTextField(
            value = title,
            onValueChange = onTitleChange,
            label = { Text("Document Title", fontSize = 12.sp) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = DarkSlate700,
                focusedTextColor = SoftWhite,
                unfocusedTextColor = SoftWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        )

        OutlinedTextField(
            value = content,
            onValueChange = onContentChange,
            label = { Text("Content Text", fontSize = 12.sp) },
            minLines = 4,
            maxLines = 8,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan,
                unfocusedBorderColor = DarkSlate700,
                focusedTextColor = SoftWhite,
                unfocusedTextColor = SoftWhite
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        )

        if (successMsg != null) {
            Text(
                text = successMsg,
                color = GreenAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        if (errorMsg != null) {
            Text(
                text = errorMsg,
                color = RedAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Button(
            onClick = onIngestSubmit,
            enabled = !isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonCyan,
                contentColor = DarkSlate900
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = DarkSlate900,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = "Upload to Database",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun ChunksList(
    chunks: List<DocumentChunk>,
    isLoading: Boolean,
    onRefresh: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "DATABASE CHUNKS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = NeonBlue
                )
                Text(
                    text = "${chunks.size} segments stored in base",
                    fontSize = 11.sp,
                    color = GreyText
                )
            }

            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .background(DarkSlate700, shape = CircleShape)
                    .size(32.dp)
            ) {
                Text(
                    text = "🔄",
                    fontSize = 12.sp,
                    color = NeonBlue
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = NeonBlue)
            }
        } else if (chunks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📂", fontSize = 32.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No document chunks stored",
                        color = GreyText,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(chunks) { chunk ->
                    var isExpanded by remember { mutableStateOf(false) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSlate900, shape = RoundedCornerShape(8.dp))
                            .border(width = 1.dp, color = DarkSlate700, shape = RoundedCornerShape(8.dp))
                            .clickable { isExpanded = !isExpanded }
                            .padding(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = chunk.title ?: "Untitled Chunk",
                                fontWeight = FontWeight.Bold,
                                color = SoftWhite,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (isExpanded) "▲" else "▼",
                                fontSize = 10.sp,
                                color = NeonBlue
                            )
                        }

                        if (chunk.id != null) {
                            Text(
                                text = "ID: ${chunk.id}",
                                fontSize = 10.sp,
                                color = GreyText,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        if (isExpanded) {
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider(color = DarkSlate700)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = chunk.content ?: chunk.text ?: "No text content.",
                                fontSize = 12.sp,
                                color = SoftWhite.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (chunk.metadata != null && chunk.metadata.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Metadata: ${chunk.metadata}",
                                    fontSize = 10.sp,
                                    color = NeonCyan,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}