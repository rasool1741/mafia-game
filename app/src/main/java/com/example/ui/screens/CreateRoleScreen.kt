package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CustomRoleEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateRoleScreen(
    viewModel: GameViewModel,
    roleId: String,
    onBack: () -> Unit
) {
    val roles by viewModel.roles.collectAsState()
    val isEditing = roleId != "new"

    // Load initial values if editing
    val roleToEdit = remember(roleId, roles) {
        if (isEditing) roles.find { it.id == roleId } else null
    }

    var name by remember { mutableStateOf(roleToEdit?.name ?: "") }
    var team by remember { mutableStateOf(roleToEdit?.team ?: "mafia") }
    var desc by remember { mutableStateOf(roleToEdit?.desc ?: "") }
    var phase by remember { mutableStateOf(roleToEdit?.phase ?: "attack") }
    var action by remember { mutableStateOf(roleToEdit?.action ?: "Kill") }
    var priority by remember { mutableStateOf((roleToEdit?.priority ?: 5).toString()) }
    var nightOrder by remember { mutableStateOf((roleToEdit?.nightOrder ?: 10).toString()) }
    var targets by remember { mutableStateOf((roleToEdit?.targets ?: 1).toString()) }
    var limit by remember { mutableStateOf(roleToEdit?.limit ?: "unlimited") }
    var cooldown by remember { mutableStateOf((roleToEdit?.cooldown ?: 0).toString()) }
    var immunity by remember { mutableStateOf(roleToEdit?.immunity ?: "none") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "ویرایش نقش: $name" else "ساخت نقش جدید",
                        fontWeight = FontWeight.Bold,
                        color = BronzeGold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBg)
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // General Info Card
            SectionCard(title = "اطلاعات پایه") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CustomTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = "نام نقش"
                    )

                    CustomDropdown(
                        label = "تیم / ساید نقش",
                        selectedOption = team,
                        options = listOf("mafia" to "🔴 مافیا", "citizen" to "🟢 شهروند", "independent" to "🔵 مستقل"),
                        onOptionSelected = { team = it }
                    )

                    CustomTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = "توضیح عملکرد و قابلیت",
                        singleLine = false,
                        maxLines = 3
                    )
                }
            }

            // Night Action Configuration Card
            SectionCard(title = "تنظیمات اکشن شب") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CustomDropdown(
                        label = "فاز اجرای توانایی",
                        selectedOption = phase,
                        options = listOf(
                            "information" to "اطلاعاتی (فاز ۱)",
                            "control" to "کنترل (فاز ۲)",
                            "role_manipulation" to "دستکاری نقش (فاز ۳)",
                            "protection" to "محافظت (فاز ۴)",
                            "attack" to "حمله (فاز ۵)",
                            "delayed_effects" to "اثرات تاخیری (فاز ۶)",
                            "post_death" to "پس از مرگ (فاز ۷)",
                            "morning" to "صبح (فاز ۸)"
                        ),
                        onOptionSelected = { phase = it }
                    )

                    CustomDropdown(
                        label = "نوع اکشن اصلی",
                        selectedOption = action,
                        options = listOf(
                            "Kill" to "Kill - شات قتل",
                            "Shoot" to "Shoot - شلیک کلانتر",
                            "EvenNightShoot" to "EvenNightShoot - جانی (شب زوج)",
                            "Protect" to "Protect - محافظت",
                            "Heal" to "Heal - درمان",
                            "Block" to "Block - بلاک توانایی",
                            "Silence" to "Silence - سکوت",
                            "DisableCitizenAbility" to "DisableCitizenAbility - مهار شهروندی",
                            "ConvertCitizenToMafia" to "ConvertCitizenToMafia - جذب مافیا",
                            "StealRole" to "StealRole - دزدیدن نقش",
                            "CopyRole" to "CopyRole - کپی نقش",
                            "DelayedDeath" to "DelayedDeath - مرگ تاخیری",
                            "None" to "None - بدون توانایی فعال"
                        ),
                        onOptionSelected = { action = it }
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CustomTextField(
                            value = nightOrder,
                            onValueChange = { nightOrder = it },
                            label = "اولویت شب (۱-۹۹)",
                            modifier = Modifier.weight(1f)
                        )
                        CustomTextField(
                            value = targets,
                            onValueChange = { targets = it },
                            label = "تعداد اهداف مجاز",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CustomDropdown(
                            label = "محدودیت استفاده",
                            selectedOption = limit,
                            options = listOf(
                                "unlimited" to "بدون محدودیت",
                                "once_per_game" to "یک بار در کل بازی",
                                "twice_per_game" to "دو بار در بازی",
                                "three_per_game" to "سه بار در بازی"
                            ),
                            onOptionSelected = { limit = it },
                            modifier = Modifier.weight(1.3f)
                        )
                        CustomTextField(
                            value = cooldown,
                            onValueChange = { cooldown = it },
                            label = "کول‌داون (فاصله شب)",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    CustomDropdown(
                        label = "🛡 شیلد محافظتی ذاتی در شب",
                        selectedOption = immunity,
                        options = listOf(
                            "none" to "ندارد",
                            "once" to "یک بار محافظت در بازی",
                            "every_night" to "هر شب مصون در برابر حمله"
                        ),
                        onOptionSelected = { immunity = it }
                    )
                }
            }

            // Save / Delete buttons
            Button(
                onClick = {
                    if (name.trim().isEmpty()) return@Button
                    val parsedPriority = priority.toIntOrNull() ?: 5
                    val parsedOrder = nightOrder.toIntOrNull() ?: 10
                    val parsedTargets = targets.toIntOrNull() ?: 1
                    val parsedCooldown = cooldown.toIntOrNull() ?: 0

                    if (isEditing) {
                        viewModel.updateCustomRole(
                            CustomRoleEntity(
                                id = roleId,
                                name = name.trim(),
                                team = team,
                                icon = roleToEdit?.icon ?: "🎭",
                                desc = desc,
                                phase = phase,
                                action = action,
                                priority = parsedPriority,
                                nightOrder = parsedOrder,
                                targets = parsedTargets,
                                limit = limit,
                                cooldown = parsedCooldown,
                                immunity = immunity,
                                isCustom = roleToEdit?.isCustom ?: false,
                                countSelected = roleToEdit?.countSelected ?: 0
                            )
                        )
                    } else {
                        viewModel.createCustomRole(
                            name = name.trim(),
                            team = team,
                            desc = desc,
                            phase = phase,
                            action = action,
                            priority = parsedPriority,
                            nightOrder = parsedOrder,
                            targets = parsedTargets,
                            limit = limit,
                            cooldown = parsedCooldown,
                            immunity = immunity
                        )
                    }
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BronzeGold)
            ) {
                Text("ذخیره نقش ✓", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DarkBg)
            }

            if (isEditing && roleToEdit?.isCustom == true) {
                Button(
                    onClick = {
                        viewModel.deleteCustomRole(roleId)
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("حذف نقش سفارشی", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = OffWhiteText)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        shape = RoundedCornerShape(12.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(DarkGreyBorder, DarkGreyBorder))
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            content()
        }
    }
}

@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    maxLines: Int = 1
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = DimMutedText, fontSize = 12.sp) },
        colors = TextFieldDefaults.colors(
            focusedTextColor = OffWhiteText,
            unfocusedTextColor = OffWhiteText,
            focusedContainerColor = DarkSurfaceLevel2,
            unfocusedContainerColor = DarkSurfaceLevel2,
            focusedIndicatorColor = BronzeGold,
            unfocusedIndicatorColor = DarkGreyBorder
        ),
        shape = RoundedCornerShape(8.dp),
        singleLine = singleLine,
        maxLines = maxLines,
        modifier = modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDropdown(
    label: String,
    selectedOption: String,
    options: List<Pair<String, String>>, // Pair of Value to DisplayLabel
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val displayLabel = options.find { it.first == selectedOption }?.second ?: selectedOption

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth()
    ) {
        TextField(
            readOnly = true,
            value = displayLabel,
            onValueChange = {},
            label = { Text(label, color = DimMutedText, fontSize = 12.sp) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = TextFieldDefaults.colors(
                focusedTextColor = OffWhiteText,
                unfocusedTextColor = OffWhiteText,
                focusedContainerColor = DarkSurfaceLevel2,
                unfocusedContainerColor = DarkSurfaceLevel2,
                focusedIndicatorColor = BronzeGold,
                unfocusedIndicatorColor = DarkGreyBorder
            ),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(DarkSurfaceLevel2)
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.second, color = OffWhiteText, fontSize = 14.sp) },
                    onClick = {
                        onOptionSelected(option.first)
                        expanded = false
                    }
                )
            }
        }
    }
}
