package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ChallengeRoom
import com.example.data.model.ChallengeStatus
import com.example.data.model.ChallengeUiState
import com.example.data.model.PlayerProfile
import com.example.data.model.sanitizeRoomCode
import com.example.data.remote.GoogleSignInButton
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.signOutGoogle
import com.example.data.repository.ChallengeRepository
import com.example.ui.FriendsChallengeViewModel
import com.example.ui.components.ChallengePlaySessionView
import com.example.ui.components.ChallengeRoomLobbyView
import com.example.ui.components.CreateChallengeDialog
import com.example.ui.components.EditNicknameDialog
import com.example.ui.i18n.ChallengeStrings
import com.example.ui.i18n.challengeStringsFor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun FriendsChallengeScreen(
    selectedLevel: CefrLevel,
    appLanguage: AppLanguage,
    onBack: () -> Unit,
    onSpeakGerman: (String) -> Unit
) {
    val strings = challengeStringsFor(appLanguage)
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        FriendsAuthGateScreen(
            strings = strings,
            onBack = onBack,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            val vm: FriendsChallengeViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        FriendsChallengeViewModel(
                            repository = ChallengeRepository(db),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName ?: user.email?.substringBefore("@") ?: "Player"
                        )
                    }
                }
            )
            FriendsChallengeContent(
                vm = vm,
                selectedLevel = selectedLevel,
                appLanguage = appLanguage,
                strings = strings,
                onBack = onBack,
                onSpeakGerman = onSpeakGerman
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FriendsAuthGateScreen(
    strings: ChallengeStrings,
    onBack: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("friends_auth_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(strings.arenaTitle, style = MaterialTheme.typography.titleLarge) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF141413), Color(0xFFC81E1E), Color(0xFFFFCE00))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Text(
                        text = strings.authTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.authSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (authError != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = authError.orEmpty(),
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    GoogleSignInButton(
                        label = strings.signInBtn,
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> authError = msg }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FriendsChallengeContent(
    vm: FriendsChallengeViewModel,
    selectedLevel: CefrLevel,
    appLanguage: AppLanguage,
    strings: ChallengeStrings,
    onBack: () -> Unit,
    onSpeakGerman: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val myRoomsState by vm.myRoomsState.collectAsStateWithLifecycle()
    val activeRoomState by vm.activeRoomState.collectAsStateWithLifecycle()
    val selectedRoomCode by vm.selectedRoomCode.collectAsStateWithLifecycle()
    val isPlaying by vm.isPlayingActiveRoom.collectAsStateWithLifecycle()
    val actionLoading by vm.actionLoading.collectAsStateWithLifecycle()
    val actionError by vm.actionError.collectAsStateWithLifecycle()
    val actionNotice by vm.actionNotice.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var joinCodeInput by remember { mutableStateOf("") }
    var localToast by remember { mutableStateOf<String?>(null) }

    val handleBack: () -> Unit = {
        when {
            isPlaying -> vm.stopPlayingInRoom()
            selectedRoomCode != null -> vm.leaveRoomView()
            else -> onBack()
        }
    }
    BackHandler(onBack = handleBack)

    if (showCreateDialog) {
        CreateChallengeDialog(
            defaultLevel = selectedLevel,
            strings = strings,
            onDismiss = { showCreateDialog = false },
            onCreate = { title, mode, level, count ->
                showCreateDialog = false
                vm.createChallenge(title, mode, level, appLanguage, count)
            }
        )
    }

    if (showEditNameDialog) {
        EditNicknameDialog(
            initialName = vm.currentDisplayName(),
            strings = strings,
            onDismiss = { showEditNameDialog = false },
            onSave = { name ->
                showEditNameDialog = false
                vm.updateNickname(name, strings.isArabic)
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(onClick = handleBack, modifier = Modifier.testTag("friends_back_btn")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (selectedRoomCode != null) selectedRoomCode.orEmpty() else strings.arenaTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    if (selectedRoomCode == null) {
                        IconButton(
                            onClick = { signOutGoogle(credentialManager, scope) },
                            modifier = Modifier.testTag("friends_sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = strings.signOutBtn)
                        }
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (actionError != null) {
                item {
                    BannerStrip(
                        text = actionError.orEmpty(),
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        onDismiss = { vm.clearMessages() }
                    )
                }
            }
            val bannerNotice = localToast ?: actionNotice
            if (bannerNotice != null) {
                item {
                    BannerStrip(
                        text = bannerNotice,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onDismiss = {
                            localToast = null
                            vm.clearMessages()
                        }
                    )
                }
            }

            if (selectedRoomCode != null) {
                when (val roomState = activeRoomState) {
                    is ChallengeUiState.Loading -> item { LoadingCard() }
                    is ChallengeUiState.Error -> item {
                        BannerStrip(
                            text = roomState.message,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            onDismiss = { vm.leaveRoomView() }
                        )
                    }
                    is ChallengeUiState.Success -> {
                        val room = roomState.data
                        if (room == null) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier.padding(20.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(strings.roomNotFoundNotice, textAlign = TextAlign.Center)
                                        Button(onClick = { vm.leaveRoomView() }) { Text(strings.backToLobbyBtn) }
                                    }
                                }
                            }
                        } else if (isPlaying) {
                            item {
                                ChallengePlaySessionView(
                                    room = room,
                                    currentUid = vm.currentUserId,
                                    strings = strings,
                                    onSpeakGerman = onSpeakGerman,
                                    onSubmitProgress = { s, c, a, st, best, done ->
                                        vm.submitAnswerProgress(room, s, c, a, st, best, done, strings.isArabic)
                                    },
                                    onFinishToLobby = { vm.stopPlayingInRoom() }
                                )
                            }
                        } else {
                            item {
                                ChallengeRoomLobbyView(
                                    room = room,
                                    currentUid = vm.currentUserId,
                                    strings = strings,
                                    onStartPlaying = { vm.startPlayingInRoom() },
                                    onRematch = {
                                        vm.createChallenge(
                                            title = room.title,
                                            mode = room.parsedMode,
                                            level = room.parsedLevel,
                                            language = appLanguage,
                                            questionCount = room.questions.size
                                        )
                                    },
                                    onCloseRoom = { vm.closeRoom(room.id, strings.isArabic) },
                                    onDeleteRoom = { vm.deleteRoom(room.id, strings.isArabic) },
                                    onCopied = { msg -> localToast = msg },
                                    onBackToArena = { vm.leaveRoomView() }
                                )
                            }
                        }
                    }
                }
            } else {
                // Lobby Dashboard
                val profile = (profileState as? ChallengeUiState.Success)?.data
                item {
                    PlayerStatsHeroCard(
                        displayName = profile?.displayName ?: vm.currentDisplayName(),
                        profile = profile,
                        strings = strings,
                        onEditName = { showEditNameDialog = true }
                    )
                }

                item {
                    Button(
                        onClick = { showCreateDialog = true },
                        enabled = !actionLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("create_challenge_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        if (actionLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.createChallengeBtn,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GroupAdd,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.joinSectionTitle,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    OutlinedTextField(
                                        value = joinCodeInput,
                                        onValueChange = { joinCodeInput = sanitizeRoomCode(it) },
                                        placeholder = { Text(strings.roomCodeHint) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("join_room_code_input"),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                }
                                Button(
                                    onClick = {
                                        vm.joinChallenge(joinCodeInput, strings.isArabic)
                                        joinCodeInput = ""
                                    },
                                    enabled = joinCodeInput.length == 6 && !actionLoading,
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("join_room_btn"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(strings.joinBtn)
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = strings.myChallengesTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                when (val roomsState = myRoomsState) {
                    is ChallengeUiState.Loading -> item { LoadingCard() }
                    is ChallengeUiState.Error -> item {
                        BannerStrip(
                            text = roomsState.message,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            onDismiss = {}
                        )
                    }
                    is ChallengeUiState.Success -> {
                        val rooms = roomsState.data
                        if (rooms.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.SportsEsports,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Text(
                                            text = strings.emptyRoomsTitle,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = strings.emptyRoomsDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            items(rooms, key = { it.id }) { room ->
                                RoomSummaryCard(
                                    room = room,
                                    currentUid = vm.currentUserId,
                                    strings = strings,
                                    onClick = { vm.openRoom(room.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerStatsHeroCard(
    displayName: String,
    profile: PlayerProfile?,
    strings: ChallengeStrings,
    onEditName: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xFF141413), Color(0xFF471212), Color(0xFFC81E1E))
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFCE00)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFF141413))
                        }
                        Column {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.arenaSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onEditName,
                        modifier = Modifier.testTag("edit_nickname_btn")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.editNameDesc, tint = Color(0xFFFFCE00))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatPill(strings.statsWins, "${profile?.wins ?: 0}", Modifier.weight(1f))
                    StatPill(strings.statsPlayed, "${profile?.matchesPlayed ?: 0}", Modifier.weight(1f))
                    StatPill(strings.statsPoints, "${profile?.totalPoints ?: 0}", Modifier.weight(1f))
                    StatPill(strings.statsBestStreak, "${profile?.bestStreak ?: 0}", Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = Color(0xFFFFCE00)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RoomSummaryCard(
    room: ChallengeRoom,
    currentUid: String,
    strings: ChallengeStrings,
    onClick: () -> Unit
) {
    val leader = room.leaderboard().firstOrNull()
    val myDone = room.playerStates[currentUid]?.completed == true
    val status = room.parsedStatus

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("room_card_${room.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = room.parsedLevel.code,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (status) {
                            ChallengeStatus.ACTIVE -> MaterialTheme.colorScheme.secondaryContainer
                            ChallengeStatus.WAITING -> MaterialTheme.colorScheme.surfaceContainerHigh
                            ChallengeStatus.CLOSED -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        }
                    ) {
                        Text(
                            text = when (status) {
                                ChallengeStatus.WAITING -> strings.statusWaiting
                                ChallengeStatus.ACTIVE -> strings.statusActive
                                ChallengeStatus.CLOSED -> strings.statusClosed
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Text(
                    text = "${if (strings.isArabic) room.parsedMode.titleAr else room.parsedMode.titleEn} · ${strings.playersCount(room.playerUids.size)} · ${room.id}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (leader != null && leader.score > 0L) {
                    Text(
                        text = "${strings.winnerLabel(leader.displayName)} (${leader.score} pts)${if (myDone) " · ${strings.doneBadge}" else ""}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun LoadingCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun BannerStrip(
    text: String,
    containerColor: Color,
    contentColor: Color,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDismiss),
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodySmall,
            color = contentColor
        )
    }
}
