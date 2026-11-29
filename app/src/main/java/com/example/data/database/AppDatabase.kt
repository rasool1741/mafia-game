package com.example.data.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.CustomRoleEntity
import com.example.data.model.GameConfigEntity
import com.example.data.model.PlayerEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface GameDao {
    // --- PLAYERS ---
    @Query("SELECT * FROM players ORDER BY sortingOrder ASC")
    fun getAllPlayersFlow(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players ORDER BY sortingOrder ASC")
    suspend fun getAllPlayers(): List<PlayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayer(player: PlayerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayers(players: List<PlayerEntity>)

    @Query("DELETE FROM players WHERE id = :id")
    suspend fun deletePlayerById(id: String)

    @Query("DELETE FROM players")
    suspend fun clearPlayers()

    @Query("SELECT * FROM players WHERE id = :id LIMIT 1")
    suspend fun getPlayerById(id: String): PlayerEntity?

    // --- ROLES ---
    @Query("SELECT * FROM roles")
    fun getAllRolesFlow(): Flow<List<CustomRoleEntity>>

    @Query("SELECT * FROM roles")
    suspend fun getAllRoles(): List<CustomRoleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRole(role: CustomRoleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoles(roles: List<CustomRoleEntity>)

    @Query("DELETE FROM roles WHERE id = :id")
    suspend fun deleteRoleById(id: String)

    @Query("SELECT * FROM roles WHERE id = :id LIMIT 1")
    suspend fun getRoleById(id: String): CustomRoleEntity?

    @Query("UPDATE roles SET countSelected = :count WHERE id = :id")
    suspend fun updateRoleCount(id: String, count: Int)

    @Query("DELETE FROM roles")
    suspend fun clearRoles()

    // --- CONFIG ---
    @Query("SELECT * FROM game_config WHERE id = 'singleton' LIMIT 1")
    fun getConfigFlow(): Flow<GameConfigEntity?>

    @Query("SELECT * FROM game_config WHERE id = 'singleton' LIMIT 1")
    suspend fun getConfig(): GameConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: GameConfigEntity)
}

@Database(entities = [PlayerEntity::class, CustomRoleEntity::class, GameConfigEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE players ADD COLUMN abilityUsed INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mafia_gm_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Populate default roles on database creation
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getDatabase(context).gameDao()
                                dao.insertRoles(getPrepopulatedRoles())
                                dao.insertConfig(GameConfigEntity())
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                val dao = getDatabase(context).gameDao()
                                val existingRoles = dao.getAllRoles()
                                val existingMap = existingRoles.associateBy { it.id }

                                val prepopulated = getPrepopulatedRoles()
                                prepopulated.forEach { prepRole ->
                                    val existing = existingMap[prepRole.id]
                                    if (existing == null) {
                                        dao.insertRole(prepRole)
                                    } else if (!existing.isCustom) {
                                        // Update default system roles with latest configuration while preserving countSelected
                                        dao.insertRole(prepRole.copy(countSelected = existing.countSelected))
                                    }
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private fun getPrepopulatedRoles(): List<CustomRoleEntity> {
            return listOf(
                // ===== MAFIA TEAM =====
                CustomRoleEntity(
                    id = "godfather",
                    name = "رئیس مافیا",
                    team = "mafia",
                    icon = "👑",
                    desc = "رهبر تیم مافیا. استعلام او برای کارآگاه منفی (شهروند) است. شلیک شب مافیا با تصمیم او انجام می‌شود.",
                    phase = "attack",
                    action = "Kill",
                    priority = 20,
                    nightOrder = 20,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "once"
                ),
                CustomRoleEntity(
                    id = "nato",
                    name = "ناتو",
                    team = "mafia",
                    icon = "🎯",
                    desc = "〽️ درصورتی که شما بتوانید نقش یک نفر را درست حدس بزنید آن شخص از بازی خارج می‌شود.\n〽️ در صورت انجام ناتویی آن شب مافیا شات ندارد.\n〽️ شما به تعداد مشخصی حق ناتویی دارید.",
                    phase = "attack",
                    action = "GuessRoleKill",
                    priority = 10,
                    nightOrder = 15,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "shayyad",
                    name = "شیاد",
                    team = "mafia",
                    icon = "🃏",
                    desc = "هر شب بیدار می‌شود و یک نفر از بازیکنان داخل بازی را انتخاب می‌کند. اگر کارآگاه در همان شب استعلام آن بازیکن را بگیرد، نتیجه استعلام برعکس جلوه داده می‌شود (مافیا منفی، شهروند مثبت).",
                    phase = "night",
                    action = "FakeInquiry",
                    priority = 30,
                    nightOrder = 30,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "simple_mafia",
                    name = "مافیا ساده",
                    team = "mafia",
                    icon = "🕶️",
                    desc = "عضو عادی تیم مافیا. در ترکیب‌های ۱۲ و ۱۳ نفره اضافه می‌شود.",
                    phase = "night",
                    action = "None",
                    priority = 25,
                    nightOrder = 999,
                    targets = 0,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "mistress",
                    name = "معشوقه",
                    team = "mafia",
                    icon = "💃",
                    desc = "قابلیت پسیو: اگر معشوقه کشته شود، مافیا در آن شب می‌تواند دو شلیک مجزا انجام دهد.",
                    phase = "passive",
                    action = "None",
                    priority = 0,
                    nightOrder = 25,
                    targets = 0,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "night_sleep",
                    name = "شب‌خسب",
                    team = "mafia",
                    icon = "😴",
                    desc = "قابلیت کنترل: اکشن یک بازیکن را به سمت یک هدف انتخابی دیگر منعکس یا منحرف مى‌کند.",
                    phase = "control",
                    action = "ReflectAction",
                    priority = 2,
                    nightOrder = 30,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "king_killer",
                    name = "شاه‌کش",
                    team = "mafia",
                    icon = "🗡️",
                    desc = "دو بار در کل بازی: او نقش دقیق یک نفر را حدس می‌زند، در صورت حدس درست آن بازیکن بدون توجه به نجات پزشک حذف می‌شود.",
                    phase = "attack",
                    action = "GuessRoleKill",
                    priority = 8,
                    nightOrder = 50,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "illusionist",
                    name = "شعبده‌باز",
                    team = "mafia",
                    icon = "🎩",
                    desc = "قابلیت شعبده: یک بازیکن شهروند را انتخاب می‌کند و توانایی شب او را برای آن شب مسدود می‌کند. نمی‌تواند یک هدف را دو شب پشت هم بزند.",
                    phase = "role_manipulation",
                    action = "DisableCitizenAbility",
                    priority = 3,
                    nightOrder = 40,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "surgeon",
                    name = "جراح",
                    team = "mafia",
                    icon = "💉",
                    desc = "مدافع گروه مافیا: یک عضو مافیا را هر شب نجات می‌دهد.",
                    phase = "protection",
                    action = "Protect",
                    priority = 4,
                    nightOrder = 60,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "psychologist",
                    name = "روانکاو",
                    team = "mafia",
                    icon = "🧠",
                    desc = "یک بار در کل بازی (از شب دوم به بعد): می‌تواند یک شهروند مظنون را به سمت تیم مافیا تغییر گرایش دهد.",
                    phase = "role_manipulation",
                    action = "ConvertCitizenToMafia",
                    priority = 3,
                    nightOrder = 70,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "bomb_maker",
                    name = "بمب‌ساز",
                    team = "mafia",
                    icon = "💣",
                    desc = "یک بار در کل بازی: در طول روز یک بازیکن بمب‌گذاری می‌شود تا اگر بمب‌ساز کشته شود، او هم با خود به بیرون ببرد.",
                    phase = "day",
                    action = "TakePlayerWithMe",
                    priority = 6,
                    nightOrder = 80,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "al_capone",
                    name = "آل کاپون",
                    team = "mafia",
                    icon = "🕶️",
                    desc = "رئیس مافیا و صاحب شات شب در سناریو زودیاک؛ استعلام او برای کارآگاه منفی است و اگر حرفه‌ای او را بزند، حرفه‌ای خارج می‌شود.",
                    phase = "attack",
                    action = "Kill",
                    priority = 20,
                    nightOrder = 20,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "once"
                ),
                CustomRoleEntity(
                    id = "bomber",
                    name = "بمب‌گذار",
                    team = "mafia",
                    icon = "🧨",
                    desc = "یک بار در بازی بمب‌گذاری می‌کند. بمب چهار سیم دارد؛ سه سیم انفجاری و یک سیم خنثی‌کننده است.",
                    phase = "night",
                    action = "PlantBomb",
                    priority = 6,
                    nightOrder = 80,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "saul_goodman",
                    name = "ساول گودمن",
                    team = "mafia",
                    icon = "💼",
                    desc = "اگر فردی از گروه مافیا خارج شود، ساول می‌تواند فقط یک‌بار به جای شلیک شب، یکی از شهروندان ساده را خریداری و به مافیای ساده تبدیل کند. اگر شهروند غیرساده یا نوستراداموس انتخاب شود، با ضربدر گرداننده مواجه شده، تبدیل انجام نمی‌شود و ابیلیتی ساول و شلیک شب مافیا می‌سوزد.",
                    phase = "night",
                    action = "ConvertCitizen",
                    priority = 30,
                    nightOrder = 22,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "matador",
                    name = "ماتادور",
                    team = "mafia",
                    icon = "🎭",
                    desc = "هر شب قابلیت یک بازیکن را برای همان شب از او می‌گیرد. دو شب متوالی نمی‌تواند یک بازیکن را انتخاب کند.",
                    phase = "night",
                    action = "BlockAbility",
                    priority = 40,
                    nightOrder = 40,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),

                // ===== CITIZEN TEAM =====
                CustomRoleEntity(
                    id = "researcher",
                    name = "محقق",
                    team = "citizen",
                    icon = "🔬",
                    desc = "هر شب یک بازیکن را انتخاب می‌کند. اگر هدف شیاد یا ناتو باشد، در صورت خروج محقق، هدف نیز همراه او از بازی خارج می‌شود.",
                    phase = "information",
                    action = "Connect",
                    priority = 10,
                    nightOrder = 10,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "detective",
                    name = "کارآگاه",
                    team = "citizen",
                    icon = "🔍",
                    desc = "هر شب یک بازیکن را بررسی می‌کند و تیم او را مشخص می‌کند. رئیس مافیا برای کارآگاه شهروند (منفی) نمایش داده می‌شود.",
                    phase = "information",
                    action = "RevealTeam",
                    priority = 40,
                    nightOrder = 40,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "doctor",
                    name = "دکتر",
                    team = "citizen",
                    icon = "👨‍⚕️",
                    desc = "هر شب می‌تواند یک بازیکن را از خطر شلیک شات‌های شب نجات دهد.",
                    phase = "protection",
                    action = "Protect",
                    priority = 60,
                    nightOrder = 60,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "sniper",
                    name = "اسنایپر",
                    team = "citizen",
                    icon = "🎯",
                    desc = "یک بار در طول بازی می‌تواند شلیک کند. شلیک به مافیا باعث حذف هدف و شلیک اشتباه به شهروند باعث خروج خود اسنایپر می‌شود. روئین‌تن با تیر شب کشته نمی‌شود.",
                    phase = "attack",
                    action = "Shoot",
                    priority = 65,
                    nightOrder = 65,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "investigator",
                    name = "بازپرس",
                    team = "citizen",
                    icon = "⚖️",
                    desc = "در شب یک‌بار در طول بازی می‌تواند عملیات بازپرسی را فعال کند و دو بازیکن را برای مرحله بازپرسی روز بعد مشخص کند. بازپرس نمی‌تواند خودش را در بازپرسی انتخاب کند.",
                    phase = "control",
                    action = "Interrogate",
                    priority = 70,
                    nightOrder = 70,
                    targets = 2,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "roein_tan",
                    name = "روئین تن",
                    team = "citizen",
                    icon = "🛡️",
                    desc = "در شب با تیر کشته نمی‌شود و در روز با رای‌گیری می‌تواند از بازی خارج شود.",
                    phase = "passive",
                    action = "None",
                    priority = 80,
                    nightOrder = 999,
                    targets = 0,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "every_night"
                ),
                CustomRoleEntity(
                    id = "simple_citizen",
                    name = "شهروند ساده",
                    team = "citizen",
                    icon = "👤",
                    desc = "عضو عادی شهروندان؛ فاقد قابلیت شبانه اختصاصی.",
                    phase = "passive",
                    action = "None",
                    priority = 100,
                    nightOrder = 999,
                    targets = 0,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "grave_digger",
                    name = "گورکن",
                    team = "citizen",
                    icon = "⛏️",
                    desc = "اطلاعاتی: شب هویت و تیم دقیق بازیکنان حذف شده تا کنون را استعلام می‌کند.",
                    phase = "information",
                    action = "RevealDeadTeams",
                    priority = 1,
                    nightOrder = 120,
                    targets = 0,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "sheriff",
                    name = "کلانتر",
                    team = "citizen",
                    icon = "⭐",
                    desc = "مهاجم شهروندان: می‌تواند شات‌های شب شلیک کند. اگر اشتباها به یک شهروند اصیل شلیک کند، خودش بلافاصله روز بعد کشته و حذف می‌شود.",
                    phase = "attack",
                    action = "Shoot",
                    priority = 8,
                    nightOrder = 110,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "sacrifice",
                    name = "فدایی",
                    team = "citizen",
                    icon = "🕊️",
                    desc = "یک بار در روز: یک بازیکن را انتخاب می‌کند تا اگر فدایی کشته شود، آن بازیکن هم با او قربانی شود.",
                    phase = "day",
                    action = "TakePlayerWithMe",
                    priority = 1,
                    nightOrder = 0,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "saba",
                    name = "صبا",
                    team = "citizen",
                    icon = "🔮",
                    desc = "دو بار در بازی: می‌تواند قابلیت شب یک بازیکن را برای یک روز کوتاه سرقت کند و او را به شهروند ساده بدل کند.",
                    phase = "role_manipulation",
                    action = "StealRole",
                    priority = 3,
                    nightOrder = 130,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "gunslinger",
                    name = "تفنگدار",
                    team = "citizen",
                    icon = "🔫",
                    desc = "پسیو: چند تفنگ با مهمات جنگی یا مشقی توزیع می‌کند تا بازیکنان روز بعد با تصمیم خود شلیک کنند.",
                    phase = "night",
                    action = "GiveBullet",
                    priority = 1,
                    nightOrder = 150,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "crooked_hand",
                    name = "دست‌کج",
                    team = "citizen",
                    icon = "✂️",
                    desc = "یک بار در کل بازی: نقشی را برای همیشه از کار انداخته و او را به ساده تبدیل مى‌کند.",
                    phase = "role_manipulation",
                    action = "RemoveRoleForever",
                    priority = 2,
                    nightOrder = 140,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "tough_guy",
                    name = "گردن‌کلفت",
                    team = "citizen",
                    icon = "💪",
                    desc = "پسیو مقاوم: در برابر اولین شلیک شب مرگبار مقاوم است و شیلد او فقط یک بار او را نجات می‌دهد.",
                    phase = "passive",
                    action = "None",
                    priority = 0,
                    nightOrder = 160,
                    targets = 0,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "once"
                ),
                CustomRoleEntity(
                    id = "mayor",
                    name = "شهردار",
                    team = "citizen",
                    icon = "🏛️",
                    desc = "یک بار در طول بازی: می‌تواند روند رای‌گیری در دادگاه روز جاری را به نفع ملغی شدن لغو کند.",
                    phase = "day",
                    action = "CancelVoting",
                    priority = 1,
                    nightOrder = 240,
                    targets = 0,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "wizard",
                    name = "جادوگر",
                    team = "citizen",
                    icon = "🧙",
                    desc = "دو بار در بازی: یک نفر را در خواب جادو می‌کند. جادوی او اکشن آن فرد را می‌بندد. اگر شب‌خسب جادو شود، فورا می‌میرد.",
                    phase = "control",
                    action = "DisableAbility",
                    priority = 2,
                    nightOrder = 170,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "carrier",
                    name = "ناقل",
                    team = "citizen",
                    icon = "🦠",
                    desc = "کنترل‌گر فیزیکی: مرگ احتمالی بازیکن را به یک شب پس از حادثه به تعویق می‌اندازد.",
                    phase = "control",
                    action = "DelayedDeath",
                    priority = 3,
                    nightOrder = 180,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "dentist",
                    name = "دندانپزشک",
                    team = "citizen",
                    icon = "🦷",
                    desc = "یک نفر را در روز کاملا سکوت و بی‌صدا می‌کند — او فردا هرگز حق صحبت ندارد.",
                    phase = "control",
                    action = "Silence",
                    priority = 2,
                    nightOrder = 190,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "inspector",
                    name = "بازپرس",
                    team = "citizen",
                    icon = "🔎",
                    desc = "پسیو: اگر مورد حمله در شب واقع شود، مهاجم بر ملا شده و یکی از بازیکنان مهاجم با او از بین می‌رود.",
                    phase = "passive",
                    action = "OnAttackRevealAndTakeOne",
                    priority = 0,
                    nightOrder = 200,
                    targets = 0,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "fortune_teller",
                    name = "رمال",
                    team = "citizen",
                    icon = "🌙",
                    desc = "دو بار در بازی: نقش یک بازیکن دیگر را کپی می‌کند و برای خود نگه می‌دارد.",
                    phase = "role_manipulation",
                    action = "CopyRole",
                    priority = 3,
                    nightOrder = 210,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "hashash",
                    name = "حشاش",
                    team = "citizen",
                    icon = "🌿",
                    desc = "یک بار استعلام ساید دقیق دارد و یک بار توانایی شلیک تک تیر مرگبار در شب.",
                    phase = "mixed",
                    action = "RevealTeam",
                    priority = 1,
                    nightOrder = 220,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "hallaj",
                    name = "حلاج",
                    team = "citizen",
                    icon = "🕯️",
                    desc = "یک بار در کل بازی: تعداد دقیق شهروندان زنده موجود در یک گروه منتخب را افشا می‌کند.",
                    phase = "information",
                    action = "CountCitizensInGroup",
                    priority = 1,
                    nightOrder = 230,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "civilian",
                    name = "شهروند ساده",
                    team = "citizen",
                    icon = "👤",
                    desc = "شهروند بی‌آزار: قدرت یا اکشن ویژه‌ای در چرخه شب ندارد، تکیه‌گاه او رای روز است.",
                    phase = "none",
                    action = "None",
                    priority = 0,
                    nightOrder = 999,
                    targets = 0,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "professional",
                    name = "حرفه‌ای",
                    team = "citizen",
                    icon = "🎯",
                    desc = "دو تیر جنگی دارد و شب‌ها می‌تواند شلیک کند؛ شلیک اشتباه باعث خروج خودش می‌شود و شلیک به زودیاک کسی را خارج نمی‌کند.",
                    phase = "attack",
                    action = "Shoot",
                    priority = 50,
                    nightOrder = 50,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "ocean",
                    name = "اوشن",
                    team = "citizen",
                    icon = "🌊",
                    desc = "در طول بازی دو شب یک شهروند را بیدار می‌کند و با او آشنا می‌شود؛ اگر مافیا یا زودیاک را بیدار کند روز بعد خودش خارج می‌شود.",
                    phase = "information",
                    action = "WakeAndMeet",
                    priority = 45,
                    nightOrder = 45,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "guardian",
                    name = "محافظ",
                    team = "citizen",
                    icon = "🛡️",
                    desc = "محافظ یکی از نقش‌های مهم مسابقه مافیا است. او در طول شب کاری انجام نمی‌دهد و در طول روز وقتی که بمب‌گذاری صورت می‌گیرد، محافظ می‌تواند خودش را فدای کسی که بمب در مقابلش قرار گرفته کند و او را از گزند بمب نجات دهد و کشته شهر شود.",
                    phase = "day",
                    action = "None",
                    priority = 0,
                    nightOrder = 0,
                    targets = 0,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "watson",
                    name = "دکتر واتسون",
                    team = "citizen",
                    icon = "👨‍⚕️",
                    desc = "هر شب جان یک نفر را نجات می‌دهد. می‌تواند جان عضو مافیا یا شهروند را نجات دهد و خودش را فقط یک بار در کل بازی می‌تواند نجات دهد.",
                    phase = "protection",
                    action = "Protect",
                    priority = 60,
                    nightOrder = 60,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "leon",
                    name = "لئون حرفه‌ای",
                    team = "citizen",
                    icon = "🔫",
                    desc = "هر شب می‌تواند به یکی از اعضای مافیا شلیک کند (حداکثر ۲ تیر). با شلیک اشتباه به شهروند خودش کشته می‌شود. یک جلیقه ضد گلوله دارد.",
                    phase = "attack",
                    action = "Shoot",
                    priority = 50,
                    nightOrder = 50,
                    targets = 1,
                    limit = "twice_per_game",
                    cooldown = 0,
                    immunity = "once"
                ),
                CustomRoleEntity(
                    id = "citizen_kane",
                    name = "همشهری کین",
                    team = "citizen",
                    icon = "📰",
                    desc = "در یکی از شب‌ها یک بازیکن را استعلام می‌کند و در صورت مافیا بودن هدف، ساید او صبح افشا می‌شود و خود کین شب بعد کشته می‌شود.",
                    phase = "night",
                    action = "AccuseMafia",
                    priority = 45,
                    nightOrder = 45,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "constantine",
                    name = "کنستانتین",
                    team = "citizen",
                    icon = "✨",
                    desc = "یک بار در طول بازی یکی از بازیکنان اخراجی را به بازی برمی‌گرداند. هدف سلاخی‌شده با حس ششم پدرخوانده قابل احضار نیست.",
                    phase = "post_death",
                    action = "Revive",
                    priority = 90,
                    nightOrder = 90,
                    targets = 1,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "none"
                ),

                // ===== INDEPENDENT TEAM =====
                CustomRoleEntity(
                    id = "johnny",
                    name = "جانی",
                    team = "independent",
                    icon = "🤠",
                    desc = "شب‌های زوج شلیک می‌کند و شب‌های زوج مصون است. به شرطی پیروز میدان است که در فینال ۳ نفره با ۱ مافیا و ۱ شهروند بماند.",
                    phase = "attack",
                    action = "EvenNightShoot",
                    priority = 7,
                    nightOrder = 300,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                ),
                CustomRoleEntity(
                    id = "zodiac",
                    name = "زودیاک",
                    team = "independent",
                    icon = "♈",
                    desc = "در شب‌های زوج به شهروند یا مافیا شلیک می‌کند؛ با شلیک شب کشته نمی‌شود، با بمب یا رای روز خارج می‌شود و اگر به محافظ شلیک کند محافظ از بازی خارج می‌شود.",
                    phase = "attack",
                    action = "EvenNightShoot",
                    priority = 7,
                    nightOrder = 310,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "every_night"
                ),
                CustomRoleEntity(
                    id = "nostradamus",
                    name = "نوستراداموس",
                    team = "independent",
                    icon = "🔮",
                    desc = "در شب معارفه سه بازیکن را انتخاب می‌کند، تعداد مافیاهای میان آن سه نفر را می‌فهمد و پیش‌بینی می‌کند کدام ساید برنده می‌شود. از شلیک شب مصون است.",
                    phase = "night_intro",
                    action = "PredictSide",
                    priority = 10,
                    nightOrder = 10,
                    targets = 3,
                    limit = "once_per_game",
                    cooldown = 0,
                    immunity = "every_night"
                ),
                CustomRoleEntity(
                    id = "jack_sparrow",
                    name = "جک اسپارو",
                    team = "independent",
                    icon = "🏴‍☠️",
                    desc = "نقش مستقل نامیرا که هر شب یک نفر را طلسم می‌کند. با شلیک شب کشته نمی‌شود و با رای روز شو می‌شود. شرط برد: خروج تمام مافیا یا رسیدن به ۳ نفر آخر.",
                    phase = "night",
                    action = "Curse",
                    priority = 35,
                    nightOrder = 35,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "every_night"
                ),
                CustomRoleEntity(
                    id = "sherlock_holmes",
                    name = "شرلوک هلمز",
                    team = "independent",
                    icon = "🕵️",
                    desc = "دو شب اول فقط نامیرا است. اگر بازیکنی را انتخاب کند نقش او را گرفته و از فردا با آن ساید و نقش بازی می‌کند و بازیکن انتخابی سلاخی می‌شود (در گزارش صبح سلاخی عنوان می‌گردد). اگر کسی را انتخاب نکند در ساید مستقل می‌ماند.",
                    phase = "night",
                    action = "SherlockTakeRole",
                    priority = 5,
                    nightOrder = 5,
                    targets = 1,
                    limit = "unlimited",
                    cooldown = 0,
                    immunity = "none"
                )
            )
        }
    }
}
