package com.example.trailmind.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.trailmind.data.remote.dto.ItineraryRequest
import com.example.trailmind.data.remote.dto.ReadyInputs
import com.example.trailmind.ui.components.ErrorBox
import com.example.trailmind.ui.home.TrailBlue
import com.example.trailmind.ui.plan.PlanTripViewModel
import com.example.trailmind.ui.theme.Pal
import com.example.trailmind.util.Resource

private val chatExamples = listOf(
    "Plan 5 days in Poon Hill for 2 people",
    "Show me hotels near Langtang Valley",
    "Is March cold in Pokhara?"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatBotScreen(
    defaultNationality: String,
    onBack: () -> Unit,
    onResult: () -> Unit,
    onUseForm: () -> Unit,
    onShowRoute: (List<String>, String?) -> Unit,
    onShowHotels: (String) -> Unit,
    planVm: PlanTripViewModel,
    chatVm: ChatTurnViewModel = viewModel()
) {
    val items by chatVm.items.collectAsState()
    val loading by chatVm.loading.collectAsState()
    val itinerary by planVm.itinerary.collectAsState()
    val generating = itinerary is Resource.Loading
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        planVm.clearItinerary()
        planVm.loadDestinations()
    }
    // a plan the user asked for is ready: open his itinerary screen
    LaunchedEffect(itinerary) {
        if (planVm.takeReadyResult()) onResult()
    }
    // keep the newest message in view
    LaunchedEffect(items.size, loading, itinerary) {
        val count = items.size + (if (loading) 1 else 0) + (if (itinerary is Resource.Error) 1 else 0)
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    val create: (ReadyInputs) -> Unit = { i ->
        val g = i.group_size ?: 2
        planVm.generate(
            ItineraryRequest(
                query = "",
                stops = i.stops,
                starting_city = i.starting_city ?: "Kathmandu",
                duration_days = i.duration_days ?: 7,
                group_size = g,
                travel_month = i.travel_month ?: "October",
                nationality_category = defaultNationality,
                traveler_type = if (g == 1) "Solo" else "Group",
                accommodation_tier = i.accommodation_tier ?: "Standard",
                transport_mode = i.transport_mode ?: "Public Bus",
                use_guide = i.use_guide ?: true,
                use_porter = i.use_porter ?: true
            )
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TrailMind Assistant", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                        Text("Trip ideas for Nepal", fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = TrailBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items) { m ->
                    val t = m.turn
                    when {
                        t == null -> ChatBubble(m)
                        t.type == "ready" -> ReadyCard(t, generating, create, onUseForm)
                        else -> ActionCard(t, onShowRoute, onShowHotels)
                    }
                }
                if (loading) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = TrailBlue)
                            Spacer(Modifier.width(8.dp))
                            Text("Thinking...", fontSize = 13.sp, color = Pal.textMuted)
                        }
                    }
                }
                (itinerary as? Resource.Error)?.let { e -> item { ErrorBox(e.message) } }
                if (items.size == 1) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            chatExamples.forEach { example ->
                                Text(
                                    example,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Pal.blueFaint)
                                        .clickable { chatVm.send(example) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    fontSize = 13.sp,
                                    color = TrailBlue
                                )
                            }
                            TextButton(onClick = onUseForm) { Text("Prefer questions one by one? Use guided questions") }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 1000) input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask about your trip...") },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TrailBlue,
                        focusedLabelColor = TrailBlue
                    )
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = { chatVm.send(input); input = "" },
                    enabled = input.isNotBlank() && !loading,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = TrailBlue)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: ChatItem) {
    val isUser = msg.role == "user"
    val isError = msg.role == "error"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Text(
            msg.text,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .background(
                    when {
                        isUser -> TrailBlue
                        isError -> Pal.errorBg
                        else -> MaterialTheme.colorScheme.surface
                    },
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = when {
                isUser -> Color.White
                isError -> Pal.red
                else -> Pal.textDark
            }
        )
    }
}

// summary card: what was understood, what was assumed, and the Create itinerary button
@Composable
private fun ReadyCard(
    t: com.example.trailmind.data.remote.dto.ChatTurnDto,
    generating: Boolean,
    onCreate: (ReadyInputs) -> Unit,
    onUseForm: () -> Unit
) {
    val i = t.inputs ?: return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Here's what I understood", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TrailBlue)
            Spacer(Modifier.height(6.dp))
            Text(t.understood ?: "", fontSize = 13.sp, color = Pal.textBody)
            if (!t.assumed.isNullOrEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Assumed: ${t.assumed.joinToString(", ")}. Use guided questions to change these.",
                    fontSize = 11.sp, color = Pal.textMuted
                )
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { onCreate(i) },
                enabled = !generating,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TrailBlue)
            ) {
                if (generating) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                } else {
                    Text("Create itinerary", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
            if (generating) {
                Spacer(Modifier.height(6.dp))
                Text("Creating your itinerary... this can take a minute.", fontSize = 12.sp, color = Pal.textMuted)
            }
            TextButton(onClick = onUseForm, modifier = Modifier.fillMaxWidth()) {
                Text("Change details (guided questions)", color = TrailBlue, fontSize = 13.sp)
            }
        }
    }
}

// small card for "route" and "hotels" requests
@Composable
private fun ActionCard(
    t: com.example.trailmind.data.remote.dto.ChatTurnDto,
    onShowRoute: (List<String>, String?) -> Unit,
    onShowHotels: (String) -> Unit
) {
    val stops = t.stops.orEmpty()
    if (stops.isEmpty()) return
    val isRoute = t.type == "route"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                if (isRoute) "Route: ${stops.joinToString(" → ")}" else "Hotels near ${stops.first()}",
                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TrailBlue
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { if (isRoute) onShowRoute(stops, t.starting_city) else onShowHotels(stops.first()) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = TrailBlue)
            ) { Text(if (isRoute) "View route" else "See hotels", color = Color.White) }
        }
    }
}