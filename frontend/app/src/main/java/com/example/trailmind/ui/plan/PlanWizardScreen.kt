package com.example.trailmind.ui.plan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.trailmind.data.remote.dto.ItineraryRequest
import com.example.trailmind.ui.components.ErrorBox
import com.example.trailmind.ui.home.TrailBlue
import com.example.trailmind.ui.home.TrailBlueDark
import com.example.trailmind.ui.home.TrailBlueFaint
import com.example.trailmind.ui.home.TrailBlueMid
import com.example.trailmind.util.Resource

private val wizCities = listOf("Kathmandu", "Chitwan", "Pokhara", "Lumbini", "Itahari", "Surkhet", "Nepalgunj")
private val wizMonths = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
)
private val wizNationalities = listOf("Domestic", "SAARC", "Foreign")
private val wizTiers = listOf("Budget", "Standard", "Luxury")
private val wizTransports = listOf("Public Bus", "Private Jeep", "Flight")
private const val WIZ_MAX_STOPS = 10

private enum class WizQuestion(val title: String, val hint: String, val icon: ImageVector) {
    CITY("Where are you starting from?", "Your starting city in Nepal", Icons.Default.MyLocation),
    STOPS("Where do you want to go?", "Pick one or more places (up to 10)", Icons.Default.Flag),
    DAYS("How many days is your trip?", "Use + and - to change", Icons.Default.Schedule),
    GROUP("How many people are travelling?", "1 means you are travelling solo", Icons.Default.Groups),
    MONTH("Which month are you travelling?", "The season affects prices", Icons.Default.CalendarMonth),
    NATIONALITY("What is your nationality?", "Permit fees depend on it", Icons.Default.Public),
    TIER("What accommodation do you prefer?", "This changes the lodging cost", Icons.Default.Hotel),
    TRANSPORT("How will you travel there?", "Main transport from your starting city", Icons.Default.DirectionsBus),
    EXTRAS("Do you want extra help?", "A guide and a porter change the total", Icons.Default.Hiking)
}

@Composable
fun PlanWizardScreen(
    defaultNationality: String,
    onBack: () -> Unit,
    onResult: () -> Unit,
    viewModel: PlanTripViewModel
) {
    val questions = WizQuestion.values()

    var stepIndex by rememberSaveable { mutableStateOf(0) }
    var startingCity by rememberSaveable { mutableStateOf("") }
    val selected = rememberSaveable(
        saver = listSaver<SnapshotStateList<String>, String>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf<String>() }
    var days by rememberSaveable { mutableStateOf(7) }
    var groupSize by rememberSaveable { mutableStateOf(2) }
    var month by rememberSaveable { mutableStateOf("") }
    var nationality by rememberSaveable { mutableStateOf(defaultNationality) }
    var tier by rememberSaveable { mutableStateOf("") }
    var transport by rememberSaveable { mutableStateOf("") }
    var useGuide by rememberSaveable { mutableStateOf(true) }
    var usePorter by rememberSaveable { mutableStateOf(true) }

    val destinationsState by viewModel.destinations.collectAsState()
    val itinerary by viewModel.itinerary.collectAsState()
    val isLoading = itinerary is Resource.Loading

    LaunchedEffect(Unit) {
        viewModel.clearItinerary()
        viewModel.loadDestinations()
    }
    LaunchedEffect(itinerary) {
        if (viewModel.takeReadyResult()) onResult()
    }

    val allDestinations = (destinationsState as? Resource.Success)?.data ?: emptyList()
    val byName = allDestinations.associateBy { it.name }
    val picked = selected.mapNotNull { byName[it] }
    val hasPorter = picked.any { it.has_porter }

    // the three rules: one blocks, two only warn
    val blocked = selected.size > days
    val warnings = buildList {
        val trekCount = picked.count { it.category == "Trekking" }
        if (!blocked && trekCount > 0 && days < 3 * trekCount) {
            add("Treks usually need several days each. Consider more days or fewer stops.")
        }
        if (picked.count { it.altitude_m >= 3000 } >= 2) {
            add("Several stops are above 3,000 m. Add rest days so your body can adjust.")
        }
    }

    val question = questions[stepIndex]
    val isLast = stepIndex == questions.size - 1

    val goBack: () -> Unit = {
        if (stepIndex > 0) stepIndex-- else onBack()
    }
    BackHandler(onBack = goBack)

    val submit: () -> Unit = {
        viewModel.generate(
            ItineraryRequest(
                query = "",
                stops = selected.toList(),
                starting_city = startingCity,
                duration_days = days,
                group_size = groupSize,
                travel_month = month,
                nationality_category = nationality,
                traveler_type = if (groupSize == 1) "Solo" else "Group",
                accommodation_tier = tier,
                transport_mode = transport,
                use_guide = useGuide,
                use_porter = usePorter && hasPorter
            )
        )
    }

    val canContinue = when (question) {
        WizQuestion.CITY -> startingCity.isNotEmpty()
        WizQuestion.STOPS -> selected.isNotEmpty()
        WizQuestion.DAYS -> !blocked
        WizQuestion.MONTH -> month.isNotEmpty()
        WizQuestion.NATIONALITY -> nationality.isNotEmpty()
        WizQuestion.TIER -> tier.isNotEmpty()
        WizQuestion.TRANSPORT -> transport.isNotEmpty()
        else -> true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        WizHeader(
            subtitle = "Question ${stepIndex + 1} of ${questions.size}",
            progress = (stepIndex + 1f) / questions.size,
            onBack = goBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Box(
                modifier = Modifier.size(60.dp).clip(CircleShape).background(TrailBlueFaint),
                contentAlignment = Alignment.Center
            ) {
                Icon(question.icon, contentDescription = null, tint = TrailBlue, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.height(16.dp))
            Text(
                question.title, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                color = com.example.trailmind.ui.theme.Pal.textDark, lineHeight = 30.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(question.hint, fontSize = 13.sp, color = com.example.trailmind.ui.theme.Pal.textMuted)
            Spacer(Modifier.height(24.dp))

            when (question) {
                WizQuestion.CITY -> WizOptions(wizCities, startingCity) { startingCity = it }
                WizQuestion.STOPS -> {
                    when (val s = destinationsState) {
                        is Resource.Error -> {
                            ErrorBox(s.message)
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = { viewModel.loadDestinations() }) { Text("Retry") }
                        }
                        is Resource.Success -> {
                            Text(
                                "${selected.size} of $WIZ_MAX_STOPS selected",
                                fontSize = 12.sp, color = com.example.trailmind.ui.theme.Pal.textMuted
                            )
                            Spacer(Modifier.height(10.dp))
                            s.data.forEach { d ->
                                val isOn = d.name in selected
                                WizOption(
                                    text = d.name,
                                    subtitle = "${d.category} - ${"%,d".format(d.altitude_m)} m",
                                    isSelected = isOn,
                                    onClick = {
                                        if (isOn) selected.remove(d.name)
                                        else if (selected.size < WIZ_MAX_STOPS) selected.add(d.name)
                                    }
                                )
                                Spacer(Modifier.height(10.dp))
                            }
                        }
                        else -> CircularProgressIndicator(color = TrailBlue)
                    }
                }
                WizQuestion.DAYS -> {
                    WizStepper(days, if (days == 1) "day" else "days", 1, 30) { days = it }
                    Spacer(Modifier.height(20.dp))
                    if (blocked) {
                        ErrorBox(
                            "${selected.size} stops need at least ${selected.size} days. " +
                                    "Add days, or go back and remove a stop."
                        )
                    }
                    warnings.forEach {
                        WizWarning(it)
                        Spacer(Modifier.height(8.dp))
                    }
                }
                WizQuestion.GROUP -> WizStepper(
                    groupSize, if (groupSize == 1) "person (solo)" else "people", 1, 20
                ) { groupSize = it }
                WizQuestion.MONTH -> WizOptions(wizMonths, month, columns = 2) { month = it }
                WizQuestion.NATIONALITY -> WizOptions(wizNationalities, nationality) { nationality = it }
                WizQuestion.TIER -> WizOptions(wizTiers, tier) { tier = it }
                WizQuestion.TRANSPORT -> WizOptions(wizTransports, transport) { transport = it }
                WizQuestion.EXTRAS -> {
                    WizToggle(Icons.Default.Hiking, "Hire a guide", null, useGuide, true) { useGuide = it }
                    Spacer(Modifier.height(10.dp))
                    WizToggle(
                        Icons.Default.Backpack, "Hire a porter",
                        if (!hasPorter) "Not available for the places you picked" else null,
                        usePorter && hasPorter, hasPorter
                    ) { usePorter = it }
                    Spacer(Modifier.height(16.dp))
                    when (val s = itinerary) {
                        is Resource.Loading -> Text(
                            "Creating your itinerary... this can take a minute.",
                            fontSize = 13.sp, color = com.example.trailmind.ui.theme.Pal.textMuted
                        )
                        is Resource.Error -> ErrorBox(s.message)
                        else -> {}
                    }
                }
            }
        }

        Button(
            onClick = { if (isLast) submit() else stepIndex++ },
            enabled = canContinue && !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .navigationBarsPadding()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = TrailBlue,
                disabledContainerColor = Color(0xFFCCCCCC)
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                Text(
                    if (isLast) "Create itinerary" else "Next",
                    fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White
                )
                if (!isLast) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                        tint = Color.White, modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WizHeader(subtitle: String, progress: Float, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(TrailBlueMid, TrailBlue, TrailBlueDark)))
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.2f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(subtitle, fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
                    Text("Guided Questions", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = Color.White,
                trackColor = Color.White.copy(alpha = 0.3f)
            )
        }
    }
}

@Composable
private fun WizOptions(
    options: List<String>,
    selected: String,
    columns: Int = 1,
    onSelect: (String) -> Unit
) {
    options.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { option ->
                WizOption(
                    text = option, subtitle = null, isSelected = option == selected,
                    modifier = Modifier.weight(1f), onClick = { onSelect(option) }
                )
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun WizOption(
    text: String,
    subtitle: String?,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) TrailBlue else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text, fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) Color.White else com.example.trailmind.ui.theme.Pal.textBody
                )
                if (subtitle != null) {
                    Text(
                        subtitle, fontSize = 11.sp,
                        color = if (isSelected) Color.White.copy(alpha = 0.85f)
                        else com.example.trailmind.ui.theme.Pal.textMuted
                    )
                }
            }
            if (isSelected) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun WizStepper(value: Int, unit: String, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilledIconButton(
            onClick = { if (value > min) onChange(value - 1) },
            enabled = value > min,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = TrailBlue)
        ) { Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = Color.White) }
        Column(Modifier.padding(horizontal = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$value", fontSize = 52.sp, fontWeight = FontWeight.Bold, color = TrailBlue)
            Text(unit, fontSize = 14.sp, color = com.example.trailmind.ui.theme.Pal.textMuted)
        }
        FilledIconButton(
            onClick = { if (value < max) onChange(value + 1) },
            enabled = value < max,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = TrailBlue)
        ) { Icon(Icons.Default.Add, contentDescription = "Increase", tint = Color.White) }
    }
}

@Composable
private fun WizToggle(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    icon, contentDescription = null,
                    tint = if (enabled) TrailBlue else Color(0xFFBBBBBB),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        title, fontSize = 15.sp,
                        color = if (enabled) com.example.trailmind.ui.theme.Pal.textDark else Color(0xFFAAAAAA)
                    )
                    if (subtitle != null) Text(subtitle, fontSize = 11.sp, color = Color(0xFFAAAAAA))
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
                colors = SwitchDefaults.colors(checkedTrackColor = TrailBlue)
            )
        }
    }
}

@Composable
private fun WizWarning(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(com.example.trailmind.ui.theme.Pal.amberBg)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Default.WarningAmber, contentDescription = null,
            tint = com.example.trailmind.ui.theme.Pal.amber, modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(message, fontSize = 12.sp, color = com.example.trailmind.ui.theme.Pal.amberText)
    }
}