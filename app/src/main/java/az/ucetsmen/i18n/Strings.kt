package az.ucetsmen.i18n

import az.ucetsmen.data.Position
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale

/** All UI text in both languages. Kept in code so the language switches instantly, without restarting. */
class Strings(
    val code: String,
    val appName: String,
    // onboarding
    val chooseLang: String, val chooseLangOther: String, val langHint: String, val next: String,
    val regTitle: String, val regSub: String, val name: String, val surname: String,
    val namePh: String, val surnamePh: String, val position: String, val perHour: String,
    val workStart: String, val helperInfo: String, val promoOn: (String) -> String, val startWork: String,
    val fillName: String,
    // timer
    val myShifts: String, val notWorkedToday: String, val tapCircle: String, val startShift: String,
    val shiftRunning: String, val startedAt: (String) -> String, val goal: (Int) -> String,
    val toGoal: (String) -> String, val goalDone: String, val sec: String, val editStart: String,
    val endShift: String, val week: String, val month: String, val year: String,
    val endConfirmTitle: String, val endConfirmText: (String, String) -> String, val cancel: String,
    // tabs
    val tabTimer: String, val tabStats: String, val tabHistory: String,
    // stats
    val stats: String, val goalLine: (Int) -> String, val shiftsCount: String, val average: String,
    val overNorm: (Int) -> String, val earnedWeek: String, val earnedIn: (String) -> String,
    val forecast: String, val toMonthEnd: String, val monthGoal: String, val left: (String) -> String,
    val aboutShifts: (Int) -> String, val tapDay: String, val legendOff: String, val legendLow: String,
    val legendMid: String, val legendHigh: String, val earnedYear: String, val noData: String,
    // history
    val history: String, val addShift: String, val export: String, val now: String,
    val manual: String, val historyHint: String, val emptyHistory: String, val nextDayShort: String,
    // edit
    val editShift: String, val newShift: String, val editSub: String, val breaksIncluded: String,
    val date: String, val start: String, val end: String, val nightBadge: String, val quickFix: String,
    val startEarlier: (Int) -> String, val endLater: (Int) -> String, val note: String, val notePh: String,
    val manualMark: String, val save: String, val delete: String, val deleteConfirm: String,
    val stillRunning: String, val endNow: String,
    // settings
    val settings: String, val profile: String, val language: String, val goalHoursLabel: String,
    val normHoursLabel: String, val reminderLabel: String, val battery: String, val batteryText: String,
    val openSettings: String, val autostart: String, val version: (String) -> String,
    val checkUpdates: String, val upToDate: String, val hoursShort: String, val change: String,
    val done: String, val promoTitle: String, val promoText: String, val ok: String,
    // update
    val updAvailable: String, val updVersion: (String, String) -> String, val updYouHave: (String) -> String,
    val whatsNew: String, val update: String, val later: String, val skip: String,
    val downloading: String, val downloadedOf: (String, String) -> String, val readyInstall: String,
    val readyText: String, val install: (String) -> String, val remindTomorrow: String,
    val allowInstall: String, val updError: String,
    // notifications
    val notifChannel: String, val notifChannelReminder: String, val notifTitle: String,
    val notifText: (String, String) -> String, val notifEnd: String, val notifOpen: String,
    val reminderTitle: String, val reminderText: (Int) -> String, val yesWorking: String,
    val notifPermission: String,
    // formatting
    val h: String, val m: String,
    val monthsNom: List<String>, val monthsGen: List<String>,
    val weekShort: List<String>, val weekFull: List<String>,
    val posName: (Position) -> String,
    val mb: String,
    val dataNote: String,
) {
    fun dur(min: Long): String = "${min / 60} $h ${(min % 60).toString().padStart(2, '0')} $m"
    fun durMs(ms: Long): String = dur(ms / 60000)
    fun money(v: Double): String = String.format(Locale.US, "%.2f", v).replace('.', ',')
    fun hm(min: Long): String = "${min / 60}:${(min % 60).toString().padStart(2, '0')}"
    fun dayMonth(d: LocalDate): String = "${d.dayOfMonth} ${monthsGen[d.monthValue - 1]}"
    fun fullDate(d: LocalDate): String = "${weekFull[d.dayOfWeek.value - 1]}, ${dayMonth(d)}"
    fun monthYear(d: LocalDate): String = "${monthsNom[d.monthValue - 1]} ${d.year}"
    fun wd(d: DayOfWeek): String = weekShort[d.value - 1]
}

private fun pad2(n: Int) = n.toString().padStart(2, '0')

val RU = Strings(
    code = "ru",
    appName = "Учёт смен",
    chooseLang = "Выберите язык", chooseLangOther = "Dil seçin", langHint = "Язык можно сменить позже в настройках",
    next = "Продолжить",
    regTitle = "Давайте знакомиться", regSub = "Данные хранятся только на вашем телефоне",
    name = "Имя", surname = "Фамилия", namePh = "Ваше имя", surnamePh = "Ваша фамилия",
    position = "Должность", perHour = "в час", workStart = "Дата начала работы",
    helperInfo = "Сотрудник, который отработал меньше 3 месяцев. После 3 месяцев работы он переходит в «Сотрудник бригады» (2,62 ₼/час).",
    promoOn = { "Переход: $it — приложение напомнит и само сменит ставку" },
    startWork = "Начать работу", fillName = "Введите имя",
    myShifts = "Мои смены", notWorkedToday = "Сегодня ещё не работали", tapCircle = "Нажмите на круг, чтобы начать",
    startShift = "Начать\nсмену", shiftRunning = "Смена идёт", startedAt = { "Начало в $it" },
    goal = { "цель $it ч" }, toGoal = { "до цели $it" }, goalDone = "цель выполнена", sec = "сек",
    editStart = "Начало", endShift = "Закончить смену", week = "Неделя", month = "Месяц", year = "Год",
    endConfirmTitle = "Закончить смену?", endConfirmText = { d, m -> "Отработано $d · $m ₼" }, cancel = "Отмена",
    tabTimer = "Таймер", tabStats = "График", tabHistory = "История",
    stats = "График", goalLine = { "цель $it ч" }, shiftsCount = "Смен", average = "В среднем",
    overNorm = { "Сверх $it ч" }, earnedWeek = "Заработано за неделю", earnedIn = { "Заработано: $it" },
    forecast = "Прогноз", toMonthEnd = "к концу месяца", monthGoal = "Цель на месяц",
    left = { "осталось $it" }, aboutShifts = { if (it <= 0) "цель выполнена" else "≈ смен: $it" },
    tapDay = "нажмите на день", legendOff = "выходной", legendLow = "до 7 ч", legendMid = "7–8,5 ч", legendHigh = "больше",
    earnedYear = "Заработано за год", noData = "Пока нет смен",
    history = "История", addShift = "Смена", export = "Экспорт", now = "сейчас", manual = "вручную",
    historyHint = "Нажмите на смену, чтобы исправить время. Забыли включить таймер — добавьте смену кнопкой «+ Смена»",
    emptyHistory = "Здесь появятся ваши смены", nextDayShort = "+1",
    editShift = "Изменить смену", newShift = "Новая смена", editSub = "Если не успели вовремя нажать кнопку",
    breaksIncluded = "перерывы входят в рабочее время", date = "Дата начала", start = "Начало", end = "Конец",
    nightBadge = "+1 день · ночная", quickFix = "Быстрая поправка",
    startEarlier = { "Начал на $it мин раньше" }, endLater = { "Ушёл на $it мин позже" },
    note = "Заметка", notePh = "Например: забыл нажать «Начать»",
    manualMark = "В истории смена будет отмечена «вручную»", save = "Сохранить", delete = "Удалить смену",
    deleteConfirm = "Удалить эту смену?", stillRunning = "Смена ещё идёт", endNow = "Закончить сейчас",
    settings = "Настройки", profile = "Профиль", language = "Язык", goalHoursLabel = "Цель на месяц, часов",
    normHoursLabel = "Норма смены, часов", reminderLabel = "Спросить «Вы ещё на работе?» через, часов",
    battery = "Работа в фоне",
    batteryText = "На Xiaomi / Redmi (HyperOS) разрешите автозапуск и снимите ограничения батареи — тогда уведомление с таймером не пропадёт.",
    openSettings = "Батарея", autostart = "Автозапуск", version = { "Версия $it" },
    checkUpdates = "Проверить обновления", upToDate = "У вас последняя версия", hoursShort = "ч", change = "Изменить",
    done = "Готово", promoTitle = "Поздравляем!",
    promoText = "Прошло 3 месяца — теперь вы «Сотрудник бригады». Ставка обновлена до 2,62 ₼/час.", ok = "Отлично",
    updAvailable = "Доступно обновление", updVersion = { v, s -> "Версия $v · $s" }, updYouHave = { "у вас $it" },
    whatsNew = "ЧТО НОВОГО", update = "Обновить", later = "Напомнить позже", skip = "Пропустить эту версию",
    downloading = "Загрузка обновления", downloadedOf = { a, b -> "$a из $b · можно свернуть приложение" },
    readyInstall = "Готово к установке",
    readyText = "Android спросит подтверждение — нажмите «Установить». Ваши смены и настройки сохранятся.",
    install = { "Установить версию $it" }, remindTomorrow = "Напомним завтра",
    allowInstall = "Разрешите установку из этого приложения и нажмите «Установить» ещё раз",
    updError = "Не удалось скачать обновление. Проверьте интернет.",
    notifChannel = "Идущая смена", notifChannelReminder = "Напоминания", notifTitle = "Смена идёт",
    notifText = { goal, rate -> "Цель в $goal · $rate ₼/час" }, notifEnd = "Закончить смену", notifOpen = "Открыть",
    reminderTitle = "Вы ещё на работе?", reminderText = { "Смена идёт уже $it ч. Если забыли её закончить — сделайте это сейчас." },
    yesWorking = "Да, работаю", notifPermission = "Разрешите уведомления, чтобы видеть таймер в шторке",
    h = "ч", m = "м",
    monthsNom = listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"),
    monthsGen = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря"),
    weekShort = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс"),
    weekFull = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"),
    posName = {
        when (it) {
            Position.TRAINER -> "Тренер"; Position.CREW -> "Сотрудник бригады"; Position.HELPER -> "Помощник сотрудника бригады"
        }
    },
    mb = "МБ",
    dataNote = "Все данные хранятся только на этом телефоне",
)

val AZ = Strings(
    code = "az",
    appName = "Növbə uçotu",
    chooseLang = "Dil seçin", chooseLangOther = "Выберите язык", langHint = "Dili sonradan ayarlarda dəyişmək olar",
    next = "Davam et",
    regTitle = "Tanış olaq", regSub = "Məlumatlar yalnız telefonunuzda saxlanılır",
    name = "Ad", surname = "Soyad", namePh = "Adınız", surnamePh = "Soyadınız",
    position = "Vəzifə", perHour = "saatlıq", workStart = "İşə başlama tarixi",
    helperInfo = "3 aydan az işləyən əməkdaş. 3 ay işlədikdən sonra «Briqada üzvü» vəzifəsinə keçir (2,62 ₼/saat).",
    promoOn = { "Keçid tarixi: $it — tətbiq xatırladacaq və dərəcəni özü dəyişəcək" },
    startWork = "İşə başla", fillName = "Adınızı daxil edin",
    myShifts = "Növbələrim", notWorkedToday = "Bu gün hələ işləməmisiniz", tapCircle = "Başlamaq üçün dairəyə toxunun",
    startShift = "Növbəni\nbaşla", shiftRunning = "Növbə gedir", startedAt = { "Başlama $it" },
    goal = { "hədəf $it saat" }, toGoal = { "hədəfə $it" }, goalDone = "hədəf yerinə yetdi", sec = "san",
    editStart = "Başlama", endShift = "Növbəni bitir", week = "Həftə", month = "Ay", year = "İl",
    endConfirmTitle = "Növbə bitsin?", endConfirmText = { d, m -> "İşlənib: $d · $m ₼" }, cancel = "Ləğv et",
    tabTimer = "Taymer", tabStats = "Qrafik", tabHistory = "Tarixçə",
    stats = "Qrafik", goalLine = { "hədəf $it s" }, shiftsCount = "Növbə", average = "Orta",
    overNorm = { "$it saatdan çox" }, earnedWeek = "Həftəlik qazanc", earnedIn = { "Qazanc: $it" },
    forecast = "Proqnoz", toMonthEnd = "ayın sonuna", monthGoal = "Aylıq hədəf",
    left = { "qalıb $it" }, aboutShifts = { if (it <= 0) "hədəf yerinə yetdi" else "≈ növbə: $it" },
    tapDay = "günə toxunun", legendOff = "istirahət", legendLow = "7 s-a qədər", legendMid = "7–8,5 s", legendHigh = "çox",
    earnedYear = "İllik qazanc", noData = "Hələ növbə yoxdur",
    history = "Tarixçə", addShift = "Növbə", export = "İxrac", now = "indi", manual = "əl ilə",
    historyHint = "Vaxtı düzəltmək üçün növbəyə toxunun. Taymeri açmağı unutmusunuzsa — «+ Növbə» ilə əlavə edin",
    emptyHistory = "Növbələriniz burada görünəcək", nextDayShort = "+1",
    editShift = "Növbəni düzəlt", newShift = "Yeni növbə", editSub = "Düyməni vaxtında basa bilmədinizsə",
    breaksIncluded = "fasilələr iş vaxtına daxildir", date = "Başlama tarixi", start = "Başlama", end = "Bitmə",
    nightBadge = "+1 gün · gecə", quickFix = "Tez düzəliş",
    startEarlier = { "$it dəq tez başladım" }, endLater = { "$it dəq gec çıxdım" },
    note = "Qeyd", notePh = "Məsələn: «Başla» düyməsini unutdum",
    manualMark = "Tarixçədə növbə «əl ilə» qeyd olunacaq", save = "Yadda saxla", delete = "Növbəni sil",
    deleteConfirm = "Bu növbə silinsin?", stillRunning = "Növbə hələ gedir", endNow = "İndi bitir",
    settings = "Ayarlar", profile = "Profil", language = "Dil", goalHoursLabel = "Aylıq hədəf, saat",
    normHoursLabel = "Növbə norması, saat", reminderLabel = "«Hələ işdəsiniz?» sualı, saat sonra",
    battery = "Fonda işləmə",
    batteryText = "Xiaomi / Redmi (HyperOS) telefonlarda avtobaşlatmaya icazə verin və batareya məhdudiyyətini götürün — taymer bildirişi itməyəcək.",
    openSettings = "Batareya", autostart = "Avtobaşlatma", version = { "Versiya $it" },
    checkUpdates = "Yeniləmələri yoxla", upToDate = "Ən son versiya quraşdırılıb", hoursShort = "s", change = "Dəyiş",
    done = "Hazır", promoTitle = "Təbrik edirik!",
    promoText = "3 ay keçdi — artıq «Briqada üzvü»siniz. Dərəcə 2,62 ₼/saat olaraq yeniləndi.", ok = "Əla",
    updAvailable = "Yeniləmə mövcuddur", updVersion = { v, s -> "Versiya $v · $s" }, updYouHave = { "sizdə $it" },
    whatsNew = "YENİLİKLƏR", update = "Yenilə", later = "Sonra xatırlat", skip = "Bu versiyanı keç",
    downloading = "Yeniləmə yüklənir", downloadedOf = { a, b -> "$a / $b · tətbiqi bağlaya bilərsiniz" },
    readyInstall = "Quraşdırmağa hazırdır",
    readyText = "Android təsdiq istəyəcək — «Quraşdır» düyməsini basın. Növbələriniz və ayarlarınız qalacaq.",
    install = { "$it versiyasını quraşdır" }, remindTomorrow = "Sabah xatırladacağıq",
    allowInstall = "Bu tətbiqdən quraşdırmaya icazə verin və yenidən «Quraşdır» basın",
    updError = "Yeniləməni yükləmək alınmadı. İnterneti yoxlayın.",
    notifChannel = "Gedən növbə", notifChannelReminder = "Xatırlatmalar", notifTitle = "Növbə gedir",
    notifText = { goal, rate -> "Hədəf $goal · $rate ₼/saat" }, notifEnd = "Növbəni bitir", notifOpen = "Aç",
    reminderTitle = "Hələ işdəsiniz?", reminderText = { "Növbə artıq $it saatdır gedir. Bitirməyi unutmusunuzsa — indi bitirin." },
    yesWorking = "Bəli, işləyirəm", notifPermission = "Taymeri bildirişdə görmək üçün bildirişlərə icazə verin",
    h = "s", m = "dəq",
    monthsNom = listOf("Yanvar", "Fevral", "Mart", "Aprel", "May", "İyun", "İyul", "Avqust", "Sentyabr", "Oktyabr", "Noyabr", "Dekabr"),
    monthsGen = listOf("yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avqust", "sentyabr", "oktyabr", "noyabr", "dekabr"),
    weekShort = listOf("B.e", "Ç.a", "Ç", "C.a", "C", "Ş", "B"),
    weekFull = listOf("Bazar ertəsi", "Çərşənbə axşamı", "Çərşənbə", "Cümə axşamı", "Cümə", "Şənbə", "Bazar"),
    posName = {
        when (it) {
            Position.TRAINER -> "Təlimçi"; Position.CREW -> "Briqada üzvü"; Position.HELPER -> "Briqada üzvü köməkçisi"
        }
    },
    mb = "MB",
    dataNote = "Bütün məlumatlar yalnız bu telefonda saxlanılır",
)

fun stringsFor(code: String): Strings = if (code == "az") AZ else RU
fun timeStr(h: Int, m: Int) = "${pad2(h)}:${pad2(m)}"
