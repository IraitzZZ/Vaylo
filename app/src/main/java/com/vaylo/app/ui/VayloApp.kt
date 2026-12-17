package com.vaylo.app.ui

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vaylo.app.ProfilePhoto
import com.vaylo.app.R
import com.vaylo.app.RideBook
import com.vaylo.app.communication.NearbyState
import com.vaylo.app.communication.NearbyStatus
import com.vaylo.app.communication.WifiDirectSession
import com.vaylo.app.communication.mesh.NeighborStatus
import com.vaylo.app.Connections
import com.vaylo.app.ui.group.VoiceChannelEntry
import com.vaylo.app.ui.group.ClusterPanel
import com.vaylo.app.ui.group.NearbyConnectionPanel

@Composable
internal fun VayloApp(connections: Connections, profilePhoto: ProfilePhoto, nav: Navigator) {
    val context = LocalContext.current.applicationContext
    val prefs = remember { context.getSharedPreferences("vaylo", Context.MODE_PRIVATE) }
    var tour by rememberSaveable {
        mutableStateOf(when {
            !prefs.getBoolean("tourSeen", false) -> TourMode.Full
            !prefs.getBoolean("setupSeen", false) -> TourMode.Setup
            else -> null
        })
    }
    var profileOpen by rememberSaveable { mutableStateOf(false) }
    var profileName by remember { mutableStateOf(prefs.getString("profileName", "").orEmpty()) }
    var section by rememberSaveable { mutableStateOf(Section.Home) }
    var tool by rememberSaveable(section) { mutableStateOf(0) }
    val log = rememberRideLog()
    val holder = rememberSaveableStateHolder()
    var book by remember {
        mutableStateOf(prefs.getString("book", null)?.let(RideBook::decode) ?: RideBook())
    }
    var rideSummary by rememberSaveable { mutableStateOf<String?>(null) }
    val save: (RideBook) -> Unit = {
        prefs.edit().putString("book", it.encode()).apply()
        book = it
    }
    val group = connections.group
    val voice by group.voiceState.collectAsState()
    val mesh by group.meshState.collectAsState()
    OutboxDispatch(mesh, group, log)
    var mode by rememberSaveable { mutableStateOf(GroupMode.Invite) }
    var managingGroup by rememberSaveable { mutableStateOf(false) }
    val nearbyState = connections.nearby
    val session = connections.direct
    val direct = nearbyState.status == NearbyStatus.Connected
    val neighbors = mesh.neighbors.count { it.status == NeighborStatus.Connected }
    val messages = if (direct) nearbyState.messages else mesh.messages
    val ready = if (direct) !nearbyState.sending else neighbors > 0 && !mesh.atCapacity
    val send: (String) -> Unit = { text ->
        if (direct) session.send(text) else group.mesh.send(text)
        Toast.makeText(context, "Envío iniciado · Entrega sin confirmar", Toast.LENGTH_SHORT).show()
    }
    val lifecycle by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val sessionKey = if (direct) "direct" else mesh.alias.takeIf { it.isNotBlank() }
    var sharingSession by rememberSaveable { mutableStateOf<String?>(null) }
    val sharePosition = sessionKey != null && sharingSession == sessionKey
    LaunchedEffect(sessionKey) {
        if (sharingSession != sessionKey) sharingSession = null
    }
    val publishPosition by androidx.compose.runtime.rememberUpdatedState<(String) -> Unit> {
        if (direct) session.send(it) else group.mesh.send(it)
    }
    val hasFix = nav.fix != null
    val canSendPosition by androidx.compose.runtime.rememberUpdatedState(ready)
    LaunchedEffect(sessionKey, sharePosition, lifecycle, hasFix) {
        if (sharePosition && hasFix && lifecycle == Lifecycle.State.RESUMED) {
            while (true) {
                if (canSendPosition) {
                    nav.fix?.point?.let { publishPosition("Posición GPS · " + it.coordinates()) }
                }
                kotlinx.coroutines.delay(15000)
            }
        }
    }
    val status = when {
        direct -> "Wi-Fi Direct"
        neighbors == 1 -> "1 conectado"
        neighbors > 1 -> "$neighbors conectados"
        mesh.status.active || nearbyState.status.active -> "Esperando grupo"
        else -> "Sin grupo"
    }
    val hadConnection = neighbors > 0 || direct
    val hasSession = mesh.status.active || nearbyState.status.active
    LaunchedEffect(hadConnection, hasSession) {
        val latest = log["link"].firstOrNull()?.substringBefore(" | ")
        val entry = if (hadConnection) "Enlace disponible" else "Sin enlace"
        if (entry != latest && (hasSession || latest == "Enlace disponible")) {
            val position = mesh.messages.lastOrNull { !it.incoming && it.text.startsWith("Km · ") }
                ?.text?.removePrefix("Km · ")
            val detail = listOfNotNull(clock(System.currentTimeMillis()), position?.let { "Última posición · $it km" })
            log.add("link", "$entry | ${detail.joinToString(" · ")}")
        }
    }
    val groupOpen = hasSession || voice.phase.active
    val inChat = section == Section.Group && tool == 1
    val closeManagement = inChat && groupOpen && managingGroup
    BackHandler(enabled = tour == null && (profileOpen || closeManagement || tool > 0 || section != Section.Home)) {
        when {
            profileOpen -> profileOpen = false
            closeManagement -> managingGroup = false
            tool > 0 -> tool = 0
            else -> section = Section.Home
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            val activeTour = tour
            if (activeTour != null) {
                Tour(setupOnly = activeTour == TourMode.Setup) {
                    prefs.edit().putBoolean("tourSeen", true).putBoolean("setupSeen", true).apply()
                    tour = null
                }
                return@Box
            }
            if (nav.driving) {
                DriveScreen(
                    nav, messages,
                    finishRide = { ride ->
                        val vehicle = book.garage.singleOrNull { log.vehicleType(it.id) == ride.type }
                        save(book.record(ride.copy(vehicleName = vehicle?.name)))
                        rideSummary = ride.id
                        nav.finish()
                    },
                    sharing = sharePosition, canShare = ready,
                    setSharing = { sharingSession = if (it) sessionKey else null },
                    group = group, voice = voice, invitation = mesh.invitation,
                )
                return@Box
            }
            book.motorcycleRides.firstOrNull { it.id == rideSummary }?.let { ride ->
                RideSummary(ride) { rideSummary = null }
            }
            val navigate: (String) -> Unit = {
                nav.search = it
                section = Section.Map
            }
            if (profileOpen) {
                holder.SaveableStateProvider("profile") {
                    ProfileScreen(
                        name = profileName,
                        saveName = {
                            prefs.edit().putString("profileName", it).apply()
                            profileName = it
                        },
                        photo = profilePhoto,
                        log = log,
                        book = book,
                        save = save,
                        close = { profileOpen = false },
                        openGarage = {
                            if (section == Section.Garage) tool = 0 else section = Section.Garage
                            profileOpen = false
                        },
                        openSetup = { tour = TourMode.Setup },
                    )
                }
                return@Box
            }
            val notice: @Composable () -> Unit = {
                if (mesh.transferFailed) Hint(stringResource(R.string.mesh_transfer_failed))
                if (mesh.atCapacity) Hint(stringResource(R.string.mesh_capacity))
            }
            NavigationFrame(
                section = section,
                mode = nav.mode,
                drive = {
                    section = Section.Map
                    if (nav.destination == null || nav.route != null) {
                        nav.start()
                    }
                },
                openProfile = { profileOpen = true },
                tool = tool,
                select = { destination ->
                    if (section == destination) tool = 0 else section = destination
                },
                selectTool = { tool = it },
                status = {
                    ConnectionBadge(status, hadConnection, voice.phase.active, voice.micMuted) {
                        if (voice.phase.active) {
                            if (section == Section.Group) tool = 0 else section = Section.Group
                        } else section = Section.Session
                    }
                    ProfileButton(profilePhoto.image) { profileOpen = true }
                },
            ) { frame ->
                holder.SaveableStateProvider(section.name + "/" + tool) {
                    if (section == Section.Map) {
                        MapScreen(nav, book, log, frame, messages, ready, sharePosition,
                            setSharing = { sharingSession = if (it) sessionKey else null })
                    } else if (inChat) {
                        GroupChat(
                            modifier = frame,
                            hasSession = groupOpen,
                            connected = hadConnection,
                            room = if (direct) "direct" else mesh.invitation?.code ?: "mesh".takeIf { groupOpen },
                            managing = managingGroup,
                            manage = { managingGroup = it },
                            messages = messages.filterNot {
                                it.incoming && it.text.startsWith("Para Vaylo ") &&
                                    !it.text.startsWith("Para ${mesh.alias} · ")
                            },
                            ready = ready,
                            send = { text -> if (direct) session.send(text) else group.mesh.send(text) },
                            notice = notice,
                        ) {
                            GroupControls(
                                mode = mode,
                                change = { mode = it; managingGroup = true },
                                meshActive = mesh.status.active || voice.phase.active,
                                nearbyState = nearbyState,
                                session = session,
                                onStart = { managingGroup = true },
                            )
                            Hint("Usa Vaylo en parado. Los participantes pueden leer y retransmitir los mensajes.")
                        }
                    } else {
                        Column(
                            frame.verticalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            notice()
                            when (section) {
                                Section.Map -> Unit
                                Section.Settings -> SettingsScreen(nav) { tour = TourMode.Setup }
                                Section.Home -> HomeScreen(nav, book, log, status,
                                    messages, { section = it }, navigate)
                                Section.Group -> when (tool) {
                                    0 -> {
                                        var showConnection by rememberSaveable { mutableStateOf(false) }
                                        var scrollToSetup by remember { mutableStateOf(false) }
                                        val setup = remember { BringIntoViewRequester() }
                                        VoiceChannelEntry(group, mesh.invitation) {
                                            showConnection = true
                                            scrollToSetup = true
                                        }
                                        if (groupOpen) {
                                            SecondaryAction({ showConnection = !showConnection }) {
                                                Text(if (showConnection) "Ocultar invitación" else "Invitar compañeros")
                                            }
                                        }
                                        if (!groupOpen || showConnection) {
                                            Column(Modifier.bringIntoViewRequester(setup)) {
                                                GroupControls(
                                                    mode = mode,
                                                    change = { mode = it },
                                                    meshActive = mesh.status.active || voice.phase.active,
                                                    nearbyState = nearbyState,
                                                    session = session,
                                                    onStart = { showConnection = true },
                                                )
                                            }
                                            LaunchedEffect(scrollToSetup) {
                                                if (scrollToSetup) {
                                                    setup.bringIntoView()
                                                    scrollToSetup = false
                                                }
                                            }
                                        }
                                    }
                                    2 -> GroupPlans(mesh, book, ready, send)
                                    3 -> Outbox(mesh, log)
                                    4 -> LinkHistory(mesh, log)
                                }
                                Section.Road -> when (tool) {
                                    1 -> RoadSensors(ready, send, log)
                                    else -> Road(messages, ready, send) { section = Section.Group }
                                }
                                Section.Routes -> when (tool) {
                                    1 -> TripPlanning(book, messages, ready, send, group, log)
                                    2 -> TripJournal(book, log)
                                    else -> Routes(book, save, messages, ready, send, mesh, group, navigate)
                                }
                                Section.Garage -> when (tool) {
                                    1 -> RunningCosts(book, log)
                                    2 -> GarageEquipment(book, messages, ready, send, log)
                                    3 -> Diagnostics(book, log)
                                    else -> Garage(book, save, log)
                                }
                                Section.Session -> Session(
                                    status, group, nearbyState.status.active, ready, send, log,
                                    clear = { group.mesh.clearHistory(); session.clearHistory() },
                                    leave = {
                                        session.stop()
                                        group.stopGroup()
                                        mode = GroupMode.Invite
                                        managingGroup = false
                                        section = Section.Group
                                    },
                                    replay = { tour = TourMode.Full },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class TourMode { Full, Setup }

private enum class GroupMode { Invite, ManualMesh, Direct }


@Composable
private fun GroupControls(
    mode: GroupMode, change: (GroupMode) -> Unit, meshActive: Boolean,
    nearbyState: NearbyState, session: WifiDirectSession, onStart: () -> Unit,
) {
    if (mode == GroupMode.Invite) {
        ClusterPanel(advanced = false, onStart = onStart)
        if (!meshActive) {
            TextButton(onClick = { change(GroupMode.ManualMesh) }) {
                Text(stringResource(R.string.invite_advanced))
            }
        }
    } else {
        val canSwitch = !nearbyState.status.active && !meshActive
        TextButton(onClick = { change(GroupMode.Invite) }, enabled = canSwitch) {
            Text(stringResource(R.string.invite_back))
        }
        SecondaryAction(
            onClick = {
                change(if (mode == GroupMode.ManualMesh) GroupMode.Direct else GroupMode.ManualMesh)
            },
            enabled = canSwitch,
        ) {
            Text(stringResource(
                if (mode == GroupMode.ManualMesh) R.string.mesh_use_direct
                else R.string.invite_manual_mesh,
            ))
        }
        when (mode) {
            GroupMode.ManualMesh -> ClusterPanel(advanced = true, onStart = onStart)
            GroupMode.Direct -> NearbyConnectionPanel(nearbyState, session)
            GroupMode.Invite -> Unit
        }
    }
}
