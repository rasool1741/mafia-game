package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*
import com.example.ui.viewmodel.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: GameViewModel,
    onNavigateToPlayers: () -> Unit,
    onNavigateToRoles: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onContinueGame: (String) -> Unit
) {
    val config by viewModel.gameConfig.collectAsState()
    val playersList by viewModel.players.collectAsState()
    
    val activeGameInSession = config.currentPhase != "setup" && playersList.isNotEmpty()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Mafia Game Master", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 20.sp) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = DarkSurface)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            
            // Sleek Hero card displaying the generated minimal mafia banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(DarkSurface)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_mafia_banner),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardButton(
                        icon = "👥",
                        title = "بازی جدید",
                        subtitle = "تنظیم بازیکنان",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToPlayers
                    )
                    DashboardButton(
                        icon = "▶️",
                        title = "ادامه بازی",
                        subtitle = "برگشت به بازی",
                        modifier = Modifier.weight(1f),
                        enabled = activeGameInSession,
                        onClick = { onContinueGame(config.currentPhase) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardButton(
                        icon = "🎭",
                        title = "نقش‌ها",
                        subtitle = "مدیریت نقش‌ها",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToRoles
                    )
                    DashboardButton(
                        icon = "⚙️",
                        title = "تنظیمات",
                        subtitle = "قوانین و تایمر",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToSettings
                    )
                }
            }

            // In-Progress Card
            if (activeGameInSession) {
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onContinueGame(config.currentPhase) },
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.linearGradient(listOf(BronzeGold, Color.Transparent))
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "بازی در جریان",
                            color = BronzeGold,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = "${playersList.size} بازیکن • روز ${config.dayNumber} • ${playersList.filter { it.alive }.size} نفر زنده",
                            color = OffWhiteText,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardButton(
    icon: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) DarkSurface else DarkSurface.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, if (enabled) DarkGreyBorder else DarkGreyBorder.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = icon,
                fontSize = 32.sp,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .alpha(if (enabled) 1f else 0.4f)
            )
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (enabled) OffWhiteText else OffWhiteText.copy(alpha = 0.4f),
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = OffWhiteText.copy(alpha = if (enabled) 0.6f else 0.3f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
