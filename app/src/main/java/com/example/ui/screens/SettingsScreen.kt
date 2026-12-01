package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import com.example.R
import com.example.data.model.DefaultLastMoveCards
import com.example.ui.theme.*
import com.example.ui.viewmodel.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit
) {
    val config by viewModel.gameConfig.collectAsState()
    val rawRoles by viewModel.roles.collectAsState()
    val lastMoveScenario by viewModel.lastMoveScenario.collectAsState()

    var turnVal by remember(config) { mutableFloatStateOf(config.turnTimerDuration.toFloat()) }
    var challengeVal by remember(config) { mutableFloatStateOf(config.challengeTimerDuration.toFloat()) }
    var customVal by remember(config) { mutableFloatStateOf(config.customTimerDuration.toFloat()) }

    var bombChecked by remember(config) { mutableStateOf(config.isBombActive) }
    var chainChecked by remember(config) { mutableStateOf(config.isChainReactionActive) }
    var godfatherInnocent by remember(config) { mutableStateOf(config.doesGodfatherShowInnocent) }
    var lmcEnabled by remember(config) { mutableStateOf(config.isLastMoveCardEnabled) }

    var showAddNewCardDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }

    val isNightMode by viewModel.isNightMode.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("تنظیمات", fontWeight = FontWeight.Bold, color = BronzeGold, fontSize = 18.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text("←", color = OffWhiteText, fontSize = 20.sp)
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            // Reset roles configuration counts
                            rawRoles.forEach { role ->
                                viewModel.changeRoleCount(role.id, -role.countSelected)
                            }
                        }
                    ) {
                        Text("ریست نقش‌ها", color = CrimsonRed, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBg)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.updateTimerSettings(turnVal.toInt(), challengeVal.toInt(), customVal.toInt())
                        viewModel.updateRuleSettings(bombChecked, chainChecked, godfatherInnocent, lmcEnabled)
                        viewModel.vibrate(30)
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BronzeGold)
                ) {
                    Text("ذخیره تنظیمات ✓", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = DarkBg)
                }
            }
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
            // Appearance (Night Mode) settings
            SectionCard(title = "تنظیمات ظاهری") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setNightMode(!isNightMode) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("حالت تاریک (Night Mode)", color = OffWhiteText, fontSize = 14.sp)
                    Switch(
                        checked = isNightMode,
                        onCheckedChange = { viewModel.setNightMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BronzeGold,
                            checkedTrackColor = AccentBlue,
                            uncheckedThumbColor = DimMutedText,
                            uncheckedTrackColor = DarkSurfaceLevel2
                        )
                    )
                }
            }

            // Timer Card Settings
            SectionCard(title = "سنجشگر تایمرها") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Turn speech duration
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("نوبت صحبت", color = OffWhiteText, fontSize = 14.sp)
                            Text("${turnVal.toInt()} ثانیه", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Slider(
                            value = turnVal,
                            onValueChange = { turnVal = it },
                            valueRange = 10f..180f,
                            steps = 33, // 5s increments
                            colors = SliderDefaults.colors(
                                thumbColor = BronzeGold,
                                activeTrackColor = BronzeGold,
                                inactiveTrackColor = DarkGreyBorder
                            )
                        )
                    }

                    // Defense / Challenge duration
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("دفاع / چلنج", color = OffWhiteText, fontSize = 14.sp)
                            Text("${challengeVal.toInt()} ثانیه", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Slider(
                            value = challengeVal,
                            onValueChange = { challengeVal = it },
                            valueRange = 10f..120f,
                            steps = 21,
                            colors = SliderDefaults.colors(
                                thumbColor = BronzeGold,
                                activeTrackColor = BronzeGold,
                                inactiveTrackColor = DarkGreyBorder
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            viewModel.resetCustomSoundUri()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed.copy(0.15f)),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CrimsonRed),
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("ریست صدای تایمر به پیش‌فرض", color = CrimsonRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Rules Panel replaced with Help Panel
            SectionCard(title = "📖 راهنمای کارکرد بازی و نرم‌افزار") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اگر برای نخستین بار از این نرم‌افزار مدیریت مافیا استفاده می‌کنید یا تمایل دارید نحوه عملکرد بخش‌های مختلف نظیر تایمرها، مدیریت نقش‌ها، روند اجرای بازی، فاز شب و روز را همراه با جزئیات بازیکنان خارج شده بدانید، بر روی دکمه زیر ضربه بزنید.",
                        color = DimMutedText,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { showHelpDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BronzeGold),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("مشاهده راهنمای جامع گام‌به‌گام 📝", color = DarkBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            // Last Move Cards Card
            SectionCard(title = "🎲 کارت حرکت آخر") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { lmcEnabled = !lmcEnabled },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = lmcEnabled,
                            onCheckedChange = { lmcEnabled = it },
                            colors = CheckboxDefaults.colors(checkedColor = BronzeGold, uncheckedColor = DarkGreyBorder)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("کارت حرکت آخر در رأی‌گیری فعال باشد", color = OffWhiteText, fontSize = 13.sp)
                    }

                    Text(
                        text = "دستهٔ کارت‌ها بر اساس سناریو:",
                        color = BronzeGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DefaultLastMoveCards.SCENARIOS.forEach { opt ->
                            val selected = lastMoveScenario == opt.id
                            Text(
                                text = opt.title,
                                color = if (selected) DarkBg else BronzeGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (selected) BronzeGold else DarkSurfaceLevel2)
                                    .clickable { viewModel.setLastMoveScenario(opt.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    if (lastMoveScenario == "zodiac") {
                        Text(
                            text = "سناریو زودیاک کارت حرکت آخر ندارد.",
                            color = DimMutedText,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("کارت‌های حرکت آخر سفارشی", color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        IconButton(onClick = { showAddNewCardDialog = true }) {
                            Text("+", color = BronzeGold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    val customCards = config.getCustomLastMoveCards()
                    if (customCards.isEmpty()) {
                        Text(
                            "هنوز کارت سفارشی اضافه نشده است.",
                            color = DimMutedText,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            customCards.forEach { card ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceLevel2),
                                    shape = RoundedCornerShape(8.dp),
                                    border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(DarkGreyBorder, DarkGreyBorder)))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(card.title, color = BronzeGold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(card.text, color = OffWhiteText, fontSize = 12.sp, lineHeight = 16.sp)
                                        }
                                        IconButton(onClick = { viewModel.deleteCustomLastMoveCard(card.id) }) {
                                            Text("✕", color = CrimsonRed, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(44.dp))
        }
    }

    if (showAddNewCardDialog) {
        var cardTitle by remember { mutableStateOf("") }
        var cardText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddNewCardDialog = false },
            containerColor = DarkSurface,
            title = { Text("➕ کارت جدید حرکت آخر", color = OffWhiteText, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomTextField(
                        value = cardTitle,
                        onValueChange = { cardTitle = it },
                        label = "تیتر کارت"
                    )
                    CustomTextField(
                        value = cardText,
                        onValueChange = { cardText = it },
                        label = "توضیحات و متن کارت",
                        singleLine = false,
                        maxLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (cardTitle.trim().isNotEmpty() && cardText.trim().isNotEmpty()) {
                            viewModel.addCustomLastMoveCard(cardTitle.trim(), cardText.trim())
                            showAddNewCardDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed)
                ) {
                    Text("ثبت", color = androidx.compose.ui.graphics.Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddNewCardDialog = false }) {
                    Text("انصراف", color = DimMutedText)
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = DarkSurface,
            title = {
                Text(
                    text = "📖 راهنمای کار با نرم‌افزار مافیا",
                    color = BronzeGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Right
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxHeight(0.85f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    HelpSectionTitle("⏱ مدیریت و عملکرد تایمرها")
                    HelpBodyText(
                        "• تنظیم زمان تایمر: در بخش سنجشگر تایمرها، می‌توانید زمان صحبت نوبت عادی یا نوبت دفاع/چلنج را با کشیدن اسلایدرها به مقدار دلخواه تغییر دهید.\n" +
                        "• ریست صدا به پیش‌فرض: در صورت تغییر آهنگ زنگ یا مشکل پخش ترک، با زدن دکمه قرمز «ریست صدای تایمر» تنظیمات صوتی به حالت کارخانه‌ای برمی‌گردد.\n" +
                        "• شروع و متوقف کردن: در صفحه بازی عادی روز، با زدن دکمه پخش (Play/مثلث) تایمر مرکزی شروع به شمارش معکوس می‌کند و دکمه دو خط یا متوقف‌کننده آن را موقتاً متوقف می‌سازد.\n" +
                        "• ریست و پاس چنل: دکمه ریست، تایمر را به ثانیه شروع انتخابی بازمی‌گرداند؛ دکمه پاس زمان، فوراً صحبت بازیکن فعلی را پایان می‌دهد و نوبت را به نفر بعدی ارسال می‌کند."
                    )
                    
                    HelpSectionTitle("🎭 تنظیم نقش‌ها و توزیع")
                    HelpBodyText(
                        "• کنترل کارت‌ها قبل از شروع: در صفحه نخست، لیست طولانی نقش‌ها (مافیا، شهروند، مستقل) وجود دارد. با فشردن + یا - تعداد کپی‌های فعال هر نقش منتخب را در این سناریو تعیین می‌کنید.\n" +
                        "• ریست تمام نقش‌ها: دکمه قرمز رنگ «ریست نقش‌ها» در بالای صفحه تنظیمات فعلی وجود دارد تا در صورت تمایل کل نقش‌های انتخاب‌شده گذشته را فورا فلیپ و صفر کنید.\n" +
                        "• اختصاص اسامی: پس از زدن شروع، اسامی بازیکنان را ثبت می‌کنید و نرم‌افزار نقش‌ها را به صورت کاملاً تصادفی بین آن‌ها تقسیم و مرتب می‌کند."
                    )

                    HelpSectionTitle("☀️ مدیریت فاز روز و گزینه‌های مخفی‌ساز")
                    HelpBodyText(
                        "• مدیریت نوبت‌ها: گرداننده بازی به راحتی ترتيب صحبت افراد و چالش‌ها را بررسی می‌کند.\n" +
                        "• رأی‌گیری روزانه: گرداننده می‌تواند به آسانی آرا مأخوذه برای کاندیداها را ثبت کند و کارت های حرکت آخر را اجرا نماید.\n" +
                        "• مخفی‌سازی با دکمه‌های 🎭 و 👁: در بالای صفحه بازی روز، دو آیکون ماسک و چشم قرار دارند. با زدن آن‌ها نقش‌ها یا نام‌های واقعی بازیکنان مخفی می‌شوند تا در صورت نمایش صفحه گوشی به بازیکنان، اطلاعات فاش نشود. نگران نباشید! این مخفی‌سازی فقط مختص فاز روز است و در صفحه رأی‌گیری یا فاز شب بازی، اطلاعات برای راحتی کار گرداننده به صورت شفاف نشان داده می‌شوند."
                    )

                    HelpSectionTitle("🌙 مدیریت فاز شب و حق حذف‌شدگان")
                    HelpBodyText(
                        "• صف شب پیشرفته: اقدامات شبانه بر اساس اولویت هر نقش در سناریو، به صورت نوبتی و اتوماتیک توسط سیستم لود می‌شوند.\n" +
                        "• تداوم حضور حذف‌شدگان در فاز شب: طبق قوانین رسمی، بازیکنان حذف شده هرگز از لیست نوبت اقدامات شبانه خارج نمی‌شوند تا حدس و گمان‌های نابجا صورت نگیرد. سیستم نام آن‌ها را به عنوان حذف‌شده با علامت قرمز ❌ در صف نگه می‌دارد اما در بالای صفحه با کادر قرمز اخطار می‌دهد که بازیکن خارج شده است و اقدامات او تاثیری ندارد؛ گرداننده به آسانی دکمه ثبت را برای عبور سریع می‌زند بدون نیاز به هیچ انتخابی."
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showHelpDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = BronzeGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("فهمیدم (بستن راهنما)", color = DarkBg, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun HelpSectionTitle(text: String) {
    Text(
        text = text,
        color = BronzeGold,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp),
        textAlign = TextAlign.Right
    )
}

@Composable
fun HelpBodyText(text: String) {
    Text(
        text = text,
        color = OffWhiteText,
        fontSize = 12.sp,
        lineHeight = 20.sp,
        textAlign = TextAlign.Right,
        modifier = Modifier.fillMaxWidth()
    )
}
