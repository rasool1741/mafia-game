package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import com.example.data.model.PlayerEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayersSetupScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onNavigateToDistribute: () -> Unit
) {
    val players by viewModel.players.collectAsState()
    
    var showSingleAddDialog by remember { mutableStateOf(false) }
    var showBulkAddDialog by remember { mutableStateOf(false) }
    
    // Autocomplete/Saved names
    val context = LocalContext.current
    val savedNames = remember {
        val sp = context.getSharedPreferences("mafia_names_pref", Context.MODE_PRIVATE)
        sp.getStringSet("saved_names", emptySet())?.toList() ?: emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنظیم بازیکنان", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                actions = {
                    IconButton(onClick = { showBulkAddDialog = true }) {
                        Text("⚡", color = OffWhiteText, fontSize = 16.sp)
                    }
                    IconButton(onClick = { showSingleAddDialog = true }) {
                        Text("+", color = BronzeGold, fontSize = 24.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            val allAssigned = players.isNotEmpty() && players.all { it.roleId != null }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Button(
                    onClick = {
                        if (players.size < 3) {
                            // Quick alert
                        } else {
                            onNavigateToDistribute()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonRed,
                        disabledContainerColor = CrimsonRed.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(10.dp),
                    enabled = players.size >= 3
                ) {
                    Text(
                        text = if (players.size < 3) "توزیع کارت (حداقل ۳ نفر)" else "توزیع کارت (${players.size} نفر) →",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = androidx.compose.ui.graphics.Color.White
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
        ) {
            if (players.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("👥", fontSize = 56.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "هنوز بازیکنی اضافه نشده",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = OffWhiteText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "با زدن دکمه + بالا بازیکن اضافه کنید یا سریع از دکمه ⚡ استفاده کنید.",
                        fontSize = 13.sp,
                        color = DimMutedText,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(players, key = { it.id }) { player ->
                        PlayerSetupRow(
                            player = player,
                            onDelete = { viewModel.deletePlayer(player.id) }
                        )
                    }
                }
            }
        }
    }

    // Single Add Dialog
    if (showSingleAddDialog) {
        var nameInput by remember { mutableStateOf("") }
        val filteredSavedNames = remember(nameInput) {
            if (nameInput.isEmpty()) {
                savedNames.filter { savedName -> players.none { player -> player.name == savedName } }
            } else {
                savedNames.filter { savedName ->
                    savedName.contains(nameInput, ignoreCase = true) && players.none { player -> player.name == savedName }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showSingleAddDialog = false },
            containerColor = DarkSurface,
            title = { Text("افزودن بازیکن جدید", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        placeholder = { Text("نام بازیکن...", color = DimMutedText) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText,
                            focusedContainerColor = DarkSurfaceLevel2,
                            unfocusedContainerColor = DarkSurfaceLevel2,
                            focusedIndicatorColor = BronzeGold,
                            unfocusedIndicatorColor = DarkGreyBorder
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (nameInput.trim().isNotEmpty()) {
                                viewModel.addPlayer(nameInput.trim())
                                val sp = context.getSharedPreferences("mafia_names_pref", Context.MODE_PRIVATE)
                                val updated = (savedNames + nameInput.trim()).toSet()
                                sp.edit().putStringSet("saved_names", updated).apply()
                                showSingleAddDialog = false
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (filteredSavedNames.isNotEmpty()) {
                        Text("اسامی پرکاربرد:", fontSize = 11.sp, color = DimMutedText, modifier = Modifier.padding(top = 4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 140.dp)
                                .border(1.dp, DarkGreyBorder, RoundedCornerShape(8.dp))
                                .background(DarkSurfaceLevel2)
                        ) {
                            LazyColumn {
                                items(filteredSavedNames) { savedName ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { nameInput = savedName }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(savedName, color = OffWhiteText, fontSize = 13.sp)
                                        Text("انتخاب", color = BronzeGold, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (nameInput.trim().isNotEmpty()) {
                            viewModel.addPlayer(nameInput.trim())
                            val sp = context.getSharedPreferences("mafia_names_pref", Context.MODE_PRIVATE)
                            val updated = (savedNames + nameInput.trim()).toSet()
                            sp.edit().putStringSet("saved_names", updated).apply()
                            showSingleAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("افزودن", color = androidx.compose.ui.graphics.Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSingleAddDialog = false }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }

    // Bulk Add Dialog
    if (showBulkAddDialog) {
        var bulkCountInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showBulkAddDialog = false },
            containerColor = DarkSurface,
            title = { Text("⚡ افزودن سریع بازیکنان", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "تعداد بازیکن مورد نیاز خود را وارد کنید؛ آن‌ها خودکار به عنوان «بازیکن ۱»، «بازیکن ۲» و ... اضافه می‌شوند.",
                        fontSize = 12.sp,
                        color = DimMutedText,
                        lineHeight = 16.sp
                    )
                    OutlinedTextField(
                        value = bulkCountInput,
                        onValueChange = { bulkCountInput = it },
                        placeholder = { Text("تعداد (مثلاً ۸)", color = DimMutedText) },
                        colors = TextFieldDefaults.colors(
                            focusedTextColor = OffWhiteText,
                            unfocusedTextColor = OffWhiteText,
                            focusedContainerColor = DarkSurfaceLevel2,
                            unfocusedContainerColor = DarkSurfaceLevel2,
                            focusedIndicatorColor = BronzeGold,
                            unfocusedIndicatorColor = DarkGreyBorder
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            val cnt = bulkCountInput.toIntOrNull() ?: 0
                            if (cnt in 1..30) {
                                viewModel.addPlayersBulk(cnt)
                                showBulkAddDialog = false
                            }
                        }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cnt = bulkCountInput.toIntOrNull() ?: 0
                        if (cnt in 1..30) {
                            viewModel.addPlayersBulk(cnt)
                            showBulkAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("تایید", color = androidx.compose.ui.graphics.Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkAddDialog = false }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }
}

@Composable
fun PlayerSetupRow(
    player: PlayerEntity,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(10.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(DarkGreyBorder, DarkGreyBorder)))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onDelete) {
                Text("✕", color = CrimsonRed, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center: Role (if assigned)
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val rText = player.receivedRole
                if (!rText.isNullOrEmpty()) {
                    Text(
                        text = rText,
                        color = BronzeGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = "بدون نقش",
                        color = DimMutedText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Player name
            Text(
                text = player.name,
                color = OffWhiteText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.5f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(DarkSurfaceLevel2, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = player.name.take(1).uppercase(),
                    color = BronzeGold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
