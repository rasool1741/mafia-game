package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomRoleEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.GameViewModel

data class ScenarioDef(
    val id: String,
    val title: String,
    val icon: String,
    val description: String,
    val playerCount: Int,
    val mafiaRoleIds: List<String>,
    val citizenRoleIds: List<String>,
    val independentRoleIds: List<String>
)

val SCENARIO_LIST = listOf(
    ScenarioDef(
        id = "shab_e_mafia",
        title = "شب مافیا",
        icon = "🌙",
        description = "سناریو اصلی و جامع شب مافیا با تمام نقش‌های تخصصی، شب‌خسب، شاه‌کش، جراح، گورکن، جانی و...",
        playerCount = 10,
        mafiaRoleIds = listOf(
            "godfather", "king_killer", "illusionist", "night_sleep",
            "bomb_maker", "surgeon", "mistress", "psychologist",
            "simple_mafia"
        ),
        citizenRoleIds = listOf(
            "sacrifice", "sheriff", "doctor", "detective", "grave_digger",
            "crooked_hand", "saba", "tough_guy", "carrier", "mayor",
            "wizard", "fortune_teller", "dentist", "simple_citizen",
            "hallaj", "hashash"
        ),
        independentRoleIds = listOf(
            "johnny"
        )
    ),
    ScenarioDef(
        id = "bazpors",
        title = "سناریو بازپرس",
        icon = "🔍",
        description = "سناریو ۱۰ نفره با بازپرس، محقق، ناتو، شیاد و روئین‌تن",
        playerCount = 10,
        mafiaRoleIds = listOf("godfather", "nato", "shayyad", "simple_mafia"),
        citizenRoleIds = listOf("researcher", "detective", "doctor", "sniper", "investigator", "roein_tan", "simple_citizen"),
        independentRoleIds = emptyList()
    ),
    ScenarioDef(
        id = "zodiac",
        title = "سناریو زودیاک",
        icon = "♈",
        description = "سناریو ۱۲ نفره با زودیاک مستقل، آل‌کاپون، شعبده‌باز، بمب‌گذار، اوشن و حرفه‌ای",
        playerCount = 12,
        mafiaRoleIds = listOf("al_capone", "illusionist", "bomber"),
        citizenRoleIds = listOf("detective", "doctor", "gunslinger", "professional", "ocean", "guardian", "simple_citizen"),
        independentRoleIds = listOf("zodiac")
    ),
    ScenarioDef(
        id = "pedarkhande",
        title = "سناریو پدرخوانده",
        icon = "👑",
        description = "سناریو ۱۱ نفره با نوستراداموس، ساول گودمن، ماتادور، دکتر واتسون، لئون و کنستانتین",
        playerCount = 11,
        mafiaRoleIds = listOf("godfather", "saul_goodman", "matador"),
        citizenRoleIds = listOf("watson", "leon", "citizen_kane", "constantine", "simple_citizen"),
        independentRoleIds = listOf("nostradamus", "jack_sparrow", "sherlock_holmes")
    )
)

fun getScenarioRoles(scen: ScenarioDef, team: String, roles: List<CustomRoleEntity>): List<CustomRoleEntity> {
    val rolesById = roles.associateBy { it.id }
    val explicitIds = when (team) {
        "mafia" -> scen.mafiaRoleIds
        "citizen" -> scen.citizenRoleIds
        "independent" -> scen.independentRoleIds
        else -> emptyList()
    }
    val explicitRoles = explicitIds.mapNotNull { rolesById[it] }

    if (scen.id == "shab_e_mafia") {
        val otherScenariosRoleIds = SCENARIO_LIST
            .filter { it.id != "shab_e_mafia" }
            .flatMap {
                when (team) {
                    "mafia" -> it.mafiaRoleIds
                    "citizen" -> it.citizenRoleIds
                    "independent" -> it.independentRoleIds
                    else -> emptyList()
                }
            }
            .toSet()
        val extraRoles = roles.filter {
            it.team == team && it.isCustom && it.id !in explicitIds && it.id !in otherScenariosRoleIds
        }
        return (explicitRoles + extraRoles).distinctBy { it.id }
    }
    return explicitRoles
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RolesSetupScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onNavigateToCreateRole: (String) -> Unit
) {
    val roles by viewModel.roles.collectAsState()
    var selectedFilter by remember { mutableStateOf("all") } // "all", "shab_e_mafia", "bazpors", "zodiac", "pedarkhande"

    // Calculate metadata
    val totalCount = roles.sumOf { it.countSelected }
    val mafiaCount = roles.filter { it.team == "mafia" }.sumOf { it.countSelected }
    val citizenCount = roles.filter { it.team == "citizen" }.sumOf { it.countSelected }
    val independentCount = roles.filter { it.team == "independent" }.sumOf { it.countSelected }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنظیم نقش‌ها و سناریوها", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigateToCreateRole("new") }) {
                        Text("+", color = BronzeGold, fontSize = 26.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header metric card
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkSurface, shape = RoundedCornerShape(12.dp))
                            .border(1.dp, DarkGreyBorder, RoundedCornerShape(12.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "مجموع نقش‌های انتخاب‌شده: $totalCount",
                                color = BronzeGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                RoleFactionBadge(text = "مافیا: $mafiaCount", color = CrimsonRed, modifier = Modifier.weight(1f))
                                RoleFactionBadge(text = "شهروند: $citizenCount", color = EmeraldGreen, modifier = Modifier.weight(1f))
                                RoleFactionBadge(text = "مستقل: $independentCount", color = Color(0xFFBAB203), modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Scenario Filter Bar
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "فیلتر و تفکیک سناریوها:",
                            color = DimMutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScenarioFilterChip(
                                title = "همه سناریوها",
                                icon = "🌐",
                                isSelected = selectedFilter == "all",
                                onClick = { selectedFilter = "all" }
                            )
                            SCENARIO_LIST.forEach { scen ->
                                ScenarioFilterChip(
                                    title = scen.title,
                                    icon = scen.icon,
                                    isSelected = selectedFilter == scen.id,
                                    onClick = { selectedFilter = scen.id }
                                )
                            }
                        }
                    }
                }

                // Quick Apply Preset Button if a specific scenario is chosen
                if (SCENARIO_LIST.any { it.id == selectedFilter }) {
                    val currentScen = SCENARIO_LIST.firstOrNull { it.id == selectedFilter }
                    if (currentScen != null) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = DarkSurfaceLevel2,
                                border = BorderStroke(1.dp, BronzeGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${currentScen.icon} ${currentScen.title} (${currentScen.playerCount} نفره)",
                                            color = BronzeGold,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = currentScen.description,
                                            color = DimMutedText,
                                            fontSize = 10.sp,
                                            lineHeight = 14.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { viewModel.applyScenarioPreset(currentScen.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = BronzeGold),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "⚡ اعمال چینش",
                                            color = Color.Black,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ==================== 🔴 MAFIA TEAM ====================
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(title = "🔴 تیم مافیا")
                }

                if (selectedFilter == "all") {
                    SCENARIO_LIST.forEach { scen ->
                        val scenarioRoles = getScenarioRoles(scen, "mafia", roles)
                        if (scenarioRoles.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SubSectionDivider(title = "نقش‌های ${scen.title}", color = CrimsonRed)
                            }
                            items(scenarioRoles, key = { "m_scen_${scen.id}_${it.id}" }) { role ->
                                RoleSelectionChip(
                                    role = role,
                                    borderColor = CrimsonRed,
                                    onIncrement = { viewModel.changeRoleCount(role.id, 1) },
                                    onDecrement = { viewModel.changeRoleCount(role.id, -1) },
                                    onLongClick = { onNavigateToCreateRole(role.id) }
                                )
                            }
                        }
                    }
                } else {
                    val scen = SCENARIO_LIST.firstOrNull { it.id == selectedFilter }
                    if (scen != null) {
                        val scenarioRoles = getScenarioRoles(scen, "mafia", roles)
                        if (scenarioRoles.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SubSectionDivider(title = "نقش‌های مافیا (${scen.title})", color = CrimsonRed)
                            }
                            items(scenarioRoles, key = { "m_filt_${selectedFilter}_${it.id}" }) { role ->
                                RoleSelectionChip(
                                    role = role,
                                    borderColor = CrimsonRed,
                                    onIncrement = { viewModel.changeRoleCount(role.id, 1) },
                                    onDecrement = { viewModel.changeRoleCount(role.id, -1) },
                                    onLongClick = { onNavigateToCreateRole(role.id) }
                                )
                            }
                        }
                    }
                }

                // ==================== 🟢 CITIZEN TEAM ====================
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(title = "🟢 تیم شهروند")
                }

                if (selectedFilter == "all") {
                    SCENARIO_LIST.forEach { scen ->
                        val scenarioRoles = getScenarioRoles(scen, "citizen", roles)
                        if (scenarioRoles.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SubSectionDivider(title = "نقش‌های ${scen.title}", color = EmeraldGreen)
                            }
                            items(scenarioRoles, key = { "c_scen_${scen.id}_${it.id}" }) { role ->
                                RoleSelectionChip(
                                    role = role,
                                    borderColor = EmeraldGreen,
                                    onIncrement = { viewModel.changeRoleCount(role.id, 1) },
                                    onDecrement = { viewModel.changeRoleCount(role.id, -1) },
                                    onLongClick = { onNavigateToCreateRole(role.id) }
                                )
                            }
                        }
                    }
                } else {
                    val scen = SCENARIO_LIST.firstOrNull { it.id == selectedFilter }
                    if (scen != null) {
                        val scenarioRoles = getScenarioRoles(scen, "citizen", roles)
                        if (scenarioRoles.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SubSectionDivider(title = "نقش‌های شهروند (${scen.title})", color = EmeraldGreen)
                            }
                            items(scenarioRoles, key = { "c_filt_${selectedFilter}_${it.id}" }) { role ->
                                RoleSelectionChip(
                                    role = role,
                                    borderColor = EmeraldGreen,
                                    onIncrement = { viewModel.changeRoleCount(role.id, 1) },
                                    onDecrement = { viewModel.changeRoleCount(role.id, -1) },
                                    onLongClick = { onNavigateToCreateRole(role.id) }
                                )
                            }
                        }
                    }
                }

                // ==================== 🔵 INDEPENDENT TEAM ====================
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(title = "🔵 بازیکنان مستقل")
                }

                if (selectedFilter == "all") {
                    SCENARIO_LIST.forEach { scen ->
                        val scenarioRoles = getScenarioRoles(scen, "independent", roles)
                        if (scenarioRoles.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SubSectionDivider(title = "نقش‌های ${scen.title}", color = Color(0xFFBAB203))
                            }
                            items(scenarioRoles, key = { "i_scen_${scen.id}_${it.id}" }) { role ->
                                RoleSelectionChip(
                                    role = role,
                                    borderColor = Color(0xFFBAB203),
                                    onIncrement = { viewModel.changeRoleCount(role.id, 1) },
                                    onDecrement = { viewModel.changeRoleCount(role.id, -1) },
                                    onLongClick = { onNavigateToCreateRole(role.id) }
                                )
                            }
                        }
                    }
                } else {
                    val scen = SCENARIO_LIST.firstOrNull { it.id == selectedFilter }
                    if (scen != null) {
                        val scenarioRoles = getScenarioRoles(scen, "independent", roles)
                        if (scenarioRoles.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SubSectionDivider(title = "نقش‌های مستقل (${scen.title})", color = Color(0xFFBAB203))
                            }
                            items(scenarioRoles, key = { "i_filt_${selectedFilter}_${it.id}" }) { role ->
                                RoleSelectionChip(
                                    role = role,
                                    borderColor = Color(0xFFBAB203),
                                    onIncrement = { viewModel.changeRoleCount(role.id, 1) },
                                    onDecrement = { viewModel.changeRoleCount(role.id, -1) },
                                    onLongClick = { onNavigateToCreateRole(role.id) }
                                )
                            }
                        } else {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text("این سناریو بازیکن مستقل ندارد", color = DimMutedText, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(4.dp))
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }
}

@Composable
fun ScenarioFilterChip(
    title: String,
    icon: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) BronzeGold else DarkSurfaceLevel2,
        border = BorderStroke(1.dp, if (isSelected) BronzeGold else DarkGreyBorder),
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = icon, fontSize = 12.sp)
            Text(
                text = title,
                color = if (isSelected) Color.Black else OffWhiteText,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        color = BronzeGold,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
    )
}

@Composable
fun SubSectionDivider(title: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = color.copy(alpha = 0.35f)
        )
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = DarkSurfaceLevel2,
            border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "⚜️ $title",
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.dp,
            color = color.copy(alpha = 0.35f)
        )
    }
}

@Composable
fun RoleFactionBadge(text: String, color: Color, modifier: Modifier = Modifier) {
    if (text.startsWith("مستقل")) {
        Box(
            modifier = modifier
                .background(Color(0xFFF0EB6A), RoundedCornerShape(20.dp))
                .border(2.dp, Color(0xFFBAB203), RoundedCornerShape(20.dp))
                .padding(vertical = 4.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    } else {
        Box(
            modifier = modifier
                .background(color.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                .padding(vertical = 4.dp, horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoleSelectionChip(
    role: CustomRoleEntity,
    borderColor: Color,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface)
            .border(
                if (role.countSelected > 0) {
                    if (role.team == "independent") 2.5.dp else 1.5.dp
                } else 1.dp,
                if (role.countSelected > 0) borderColor else DarkGreyBorder,
                RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = onIncrement,
                onLongClick = onLongClick
            )
    ) {
        // Selection count badge at the top
        if (role.countSelected > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-6).dp)
                    .background(BronzeGold, CircleShape)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = role.countSelected.toString(),
                    color = Color(0xFF111115),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 12.dp, start = 8.dp, end = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = role.icon, fontSize = 28.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = role.name,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = OffWhiteText,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(10.dp))
            
            // Modifier Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Decrement Button
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(DarkSurfaceLevel3, RoundedCornerShape(4.dp))
                        .clickable { onDecrement() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("−", color = OffWhiteText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Text(
                    text = role.countSelected.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (role.countSelected > 0) BronzeGold else DimMutedText
                )

                // Increment Button
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(DarkSurfaceLevel3, RoundedCornerShape(4.dp))
                        .clickable { onIncrement() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", color = OffWhiteText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

