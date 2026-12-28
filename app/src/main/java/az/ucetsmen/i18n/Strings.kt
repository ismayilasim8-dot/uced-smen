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
    val planChannel: String,
    val planSoonTitle: (String) -> String,
    val planSoonText: (String) -> String,
    val lateTitle: String,
    val lateText: (String) -> String,
    val startFrom: (String) -> String,
    val notifStart: String,
    val hintBefore: String,
    val hintAfter: String,
    val endFaceId: String,
    val nextShift: String,
    val today: String,
    val tomorrow: String,
    val tabPlan: String,
    val planTitle: String,
    val planSub: String,
    val thisWeek: String,
    val nextWeek: String,
    val plannedHours: String,
    val expected: String,
    val copyWeek: String,
    val copied: String,
    val share: String,
    val addPlan: String,
    val templates: String,
    val remindBefore: String,
    val off: String,
    val lateRemindLabel: String,
    val myPlan: String,
    val planned: String,
    val dndTitle: String,
    val dndText: String,
    val dndGrant: String,
    val dndNeedAccess: String,
    val dndReady: String,
    val howTo: String,
    val tutNext: String,
    val tutDone: String,
    val tutSkip: String,
    val tut: List<Pair<String, String>>,
    val reportTitle: String,
    val last7: String,
    val last14: String,
    val monthShort: String,
    val customRange: String,
    val from: String,
    val to: String,
    val max31: String,
    val download: String,
    val savedGallery: String,
    val saveFailed: String,
    val themeLight: String,
    val themeDark: String,
    val csvTable: String,
    val close: String,
) {
    // Added in 1.3 as properties: a JVM method may take at most 255 parameters.
    lateinit var shiftsWord: (Int) -> String
    lateinit var monthsDat: List<String>
    lateinit var recapReady: (String) -> String
    lateinit var recapCardSub: (String, String, String) -> String
    lateinit var recapHeader: (String) -> String
    lateinit var recapHello: (String, String) -> String
    lateinit var workedLabel: String
    lateinit var shiftsAvg: (String, String) -> String
    lateinit var andEarned: String
    lateinit var vsPrev: (String, String, Int) -> String
    lateinit var timeAtWork: String
    lateinit var goalOf: (Int) -> String
    lateinit var goalOverBy: (String) -> String
    lateinit var goalShortBy: (String) -> String
    lateinit var nightShiftsLabel: String
    lateinit var recordsLabel: String
    lateinit var recordsTitle: (String) -> String
    lateinit var longestShift: String
    lateinit var busiestWeek: String
    lateinit var bySchedule: String
    lateinit var keptOf: (Int, Int) -> String
    lateinit var mostStart: String
    lateinit var atTime: (String) -> String
    lateinit var commentsLabel: String
    lateinit var noticed: String
    lateinit var cGoalOver: (String) -> String
    lateinit var cGoalShort: (String) -> String
    lateinit var cMore: (String) -> String
    lateinit var cLess: (String) -> String
    lateinit var cLong: (Int, Int) -> String
    lateinit var cNight: (Int) -> String
    lateinit var cForecast: (String) -> String
    lateinit var cFirst: String
    lateinit var doneBtn: String
    lateinit var monthRecap: String
    lateinit var weOnIphone: String
    lateinit var iphTitle: String
    lateinit var iphSub: String
    lateinit var iphScan: String
    lateinit var iphScanSub: String
    lateinit var iphStep1: String
    lateinit var iphStep2: String
    lateinit var iphStep3: String
    lateinit var copy: String
    lateinit var linkCopied: String
    lateinit var sendLink: String
    lateinit var iphNote: String
    lateinit var calcTitle: String
    lateinit var calcModes: List<String>
    lateinit var calcHint: String
    lateinit var addShiftCalc: String
    lateinit var totalFor: (String) -> String
    lateinit var earnings: String
    lateinit var normTotal: (String) -> String
    lateinit var overBy: (String) -> String
    lateinit var underBy: (String) -> String
    lateinit var saveToHistory: String
    lateinit var saveHistTitle: String
    lateinit var saveHistText: String
    lateinit var savedToHistory: String
    lateinit var sumHint: String
    lateinit var addRow: String
    lateinit var totalWord: String
    lateinit var goalHint: String
    lateinit var needAtRate: (String) -> String
    lateinit var shiftsOf: (String, Int) -> String
    lateinit var inYourPace: (Int) -> String
    lateinit var decimalH: (String) -> String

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
    planChannel = "Расписание",
    planSoonTitle = { "Смена через $it" },
    planSoonText = { "$it · включите таймер до Face-ID на входе" },
    lateTitle = "Смена уже началась",
    lateText = { "По расписанию с $it, а таймер не запущен" },
    startFrom = { "Начать с $it" },
    notifStart = "Начать смену",
    hintBefore = "Нажмите до Face-ID на входе",
    hintAfter = "Сначала Face-ID на выходе, потом «Закончить смену»",
    endFaceId = "Убедитесь, что уже отметились по Face-ID на выходе.",
    nextShift = "Следующая смена",
    today = "сегодня",
    tomorrow = "завтра",
    tabPlan = "План",
    planTitle = "Расписание",
    planSub = "Нажмите на день, чтобы вписать смену",
    thisWeek = "Эта неделя",
    nextWeek = "Следующая неделя",
    plannedHours = "По плану",
    expected = "Ожидается",
    copyWeek = "Повторить эту неделю на следующую",
    copied = "Расписание скопировано на следующую неделю",
    share = "Поделиться",
    addPlan = "Смена по плану",
    templates = "Частое время",
    remindBefore = "Напомнить до смены",
    off = "выкл",
    lateRemindLabel = "Напомнить, если смена началась, а таймер не включён",
    myPlan = "Моё расписание",
    planned = "план",
    dndTitle = "«Не беспокоить» на смене",
    dndText = "Пока идёт смена, телефон не отвлекает звонками и уведомлениями. Будильники и избранные контакты проходят. После смены режим выключается сам.",
    dndGrant = "Разрешить доступ",
    dndNeedAccess = "Нужно разрешение: найдите «Учёт смен» в списке и включите",
    dndReady = "Доступ есть — режим включится при старте смены",
    howTo = "Как пользоваться",
    tutNext = "Далее",
    tutDone = "Понятно, начинаем",
    tutSkip = "Пропустить",
    tut = listOf(
        "Добро пожаловать!" to "Покажем за минуту, как правильно отмечать смены, чтобы часы и зарплата всегда совпадали.",
        "Пришли на работу" to "Сначала нажмите «Начать смену» в приложении и только потом проходите Face-ID на входе. Так таймер не упустит ни минуты.",
        "Уходите с работы" to "Наоборот: сначала пройдите Face-ID на выходе, а уже после этого нажмите «Закончить смену».",
        "Таймер всегда с вами" to "Время видно в шторке уведомлений, даже если закрыть приложение. На время смены включается «Не беспокоить», чтобы ничего не отвлекало.",
        "Забыли нажать?" to "Ничего страшного: во вкладке «История» нажмите на смену и поправьте время. Включили таймер поздно — нажмите «✎ Начало».",
        "Впишите расписание" to "Во вкладке «План» отметьте смены на ближайшие дни. Приложение напомнит заранее и покажет, сколько вы заработаете.",
    ),
    reportTitle = "Отчёт картинкой",
    last7 = "7 дней",
    last14 = "14 дней",
    monthShort = "Месяц",
    customRange = "Свой",
    from = "С",
    to = "По",
    max31 = "Не больше 31 дня — период сокращён",
    download = "Скачать",
    savedGallery = "Сохранено в Галерею, папка «Ucet smen»",
    saveFailed = "Не удалось сохранить",
    themeLight = "Светлая",
    themeDark = "Тёмная",
    csvTable = "Таблица (CSV)",
    close = "Закрыть",
).apply {
    shiftsWord = { n -> if (n % 10 == 1 && n % 100 != 11) "$n смена" else if (n % 10 in 2..4 && n % 100 !in 12..14) "$n смены" else "$n смен" }
    monthsDat = listOf("январю", "февралю", "марту", "апрелю", "маю", "июню", "июлю", "августу", "сентябрю", "октябрю", "ноябрю", "декабрю")
    recapReady = { "Итоги $it готовы" }
    recapCardSub = { m, h, n -> "$m ₼ · $h · $n — посмотрите, как прошёл месяц" }
    recapHeader = { "Итоги $it" }
    recapHello = { n, m -> if (n.isBlank()) "$m позади" else "$n, $m позади" }
    workedLabel = "За месяц вы отработали"
    shiftsAvg = { n, a -> "$n · в среднем $a" }
    andEarned = "и заработали"
    vsPrev = { d, pct, mi -> "$d ₼ ($pct) к ${listOf("январю", "февралю", "марту", "апрелю", "маю", "июню", "июлю", "августу", "сентябрю", "октябрю", "ноябрю", "декабрю")[mi]}" }
    timeAtWork = "Время на работе"
    goalOf = { "цели $it ч" }
    goalOverBy = { "цель перевыполнена на $it" }
    goalShortBy = { "до цели не хватило $it" }
    nightShiftsLabel = "Ночных смен"
    recordsLabel = "Рекорды месяца"
    recordsTitle = { "Ваш $it в цифрах" }
    longestShift = "Самая длинная смена"
    busiestWeek = "Самая загруженная неделя"
    bySchedule = "По расписанию"
    keptOf = { k, t -> "$k из $t смен вовремя" }
    mostStart = "Чаще всего начинали"
    atTime = { "в $it" }
    commentsLabel = "Комментарий приложения"
    noticed = "Что мы заметили"
    cGoalOver = { "Цель перевыполнена на $it — отличный темп!" }
    cGoalShort = { "До цели не хватило $it. В следующем месяце получится!" }
    cMore = { "Вы заработали на $it ₼ больше, чем в прошлом месяце." }
    cLess = { "В этом месяце вышло на $it ₼ меньше, чем в прошлом." }
    cLong = { n, norm -> "Смен длиннее $norm ч: $n — не забывайте отдыхать." }
    cNight = { "Ночных смен: $it — берегите режим сна." }
    cForecast = { "Если следующий месяц пройдёт в том же темпе, вы заработаете около $it ₼." }
    cFirst = "Это ваш первый месяц в приложении — дальше будет с чем сравнить."
    doneBtn = "Готово"
    monthRecap = "Итоги месяца"
    weOnIphone = "Мы в iPhone"
    iphTitle = "Теперь и на iPhone"
    iphSub = "Поделитесь с коллегами, у кого iPhone"
    iphScan = "Наведите камеру iPhone на код"
    iphScanSub = "Ссылка откроется в Safari — дальше по шагам ниже"
    iphStep1 = "Откройте ссылку именно в Safari"
    iphStep2 = "Нажмите «Поделиться» → «На экран „Домой“»"
    iphStep3 = "Готово — открывайте с иконки на экране"
    copy = "Копировать"
    linkCopied = "Ссылка скопирована"
    sendLink = "Отправить ссылку коллеге"
    iphNote = "На iPhone данные хранятся отдельно: смены с этого телефона туда не переносятся."
    calcTitle = "Калькулятор часов"
    calcModes = listOf("Смена", "Сложить", "Цель")
    calcHint = "Впишите приход и уход — часы посчитаются сами"
    addShiftCalc = "Добавить смену"
    totalFor = { "Итого за $it" }
    earnings = "Заработок"
    normTotal = { "Норма $it" }
    overBy = { "сверх нормы +$it" }
    underBy = { "до нормы −$it" }
    saveToHistory = "Записать в историю"
    saveHistTitle = "С какой даты записать?"
    saveHistText = "Смены лягут по одной на день, начиная с выбранной даты."
    savedToHistory = "Записано в историю"
    sumHint = "Сложите несколько отрезков времени"
    addRow = "Добавить"
    totalWord = "Итого"
    goalHint = "Сколько нужно работать, чтобы заработать"
    needAtRate = { "нужно отработать по ставке $it ₼" }
    shiftsOf = { n, norm -> "≈ $n по $norm ч" }
    inYourPace = { "В вашем темпе — примерно за $it дн." }
    decimalH = { "$it ч в десятичных" }
}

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
    planChannel = "Cədvəl",
    planSoonTitle = { "Növbəyə $it qalıb" },
    planSoonText = { "$it · girişdə Face-ID-dən əvvəl taymeri işə salın" },
    lateTitle = "Növbə artıq başlayıb",
    lateText = { "Cədvəl üzrə başlama: $it, taymer isə işləmir" },
    startFrom = { "Başla ($it)" },
    notifStart = "Növbəni başla",
    hintBefore = "Girişdə Face-ID-dən əvvəl basın",
    hintAfter = "Əvvəl çıxışda Face-ID, sonra «Növbəni bitir»",
    endFaceId = "Çıxışda Face-ID ilə qeyd olunduğunuza əmin olun.",
    nextShift = "Növbəti növbə",
    today = "bu gün",
    tomorrow = "sabah",
    tabPlan = "Cədvəl",
    planTitle = "Cədvəl",
    planSub = "Növbə yazmaq üçün günə toxunun",
    thisWeek = "Bu həftə",
    nextWeek = "Gələn həftə",
    plannedHours = "Plana görə",
    expected = "Gözlənilir",
    copyWeek = "Bu həftəni gələn həftəyə köçür",
    copied = "Cədvəl gələn həftəyə köçürüldü",
    share = "Paylaş",
    addPlan = "Planlı növbə",
    templates = "Tez-tez seçilən vaxt",
    remindBefore = "Növbədən əvvəl xatırlat",
    off = "söndür",
    lateRemindLabel = "Növbə başlayıb, taymer işləmirsə xatırlat",
    myPlan = "Mənim cədvəlim",
    planned = "plan",
    dndTitle = "Növbədə «Narahat etməyin»",
    dndText = "Növbə gedərkən telefon zəng və bildirişlərlə diqqəti yayındırmır. Zəngli saat və seçilmiş kontaktlar keçir. Növbədən sonra rejim özü sönür.",
    dndGrant = "İcazə ver",
    dndNeedAccess = "İcazə lazımdır: siyahıda «Növbə uçotu» tapıb aktiv edin",
    dndReady = "İcazə var — növbə başlayanda rejim açılacaq",
    howTo = "Necə istifadə etməli",
    tutNext = "Növbəti",
    tutDone = "Aydındır, başlayaq",
    tutSkip = "Keç",
    tut = listOf(
        "Xoş gəlmisiniz!" to "Bir dəqiqədə göstərək: növbələri necə düzgün qeyd etməli ki, saatlar və maaş həmişə üst-üstə düşsün.",
        "İşə gəldiniz" to "Əvvəl tətbiqdə «Növbəni başla» basın, yalnız sonra girişdə Face-ID-dən keçin. Belə taymer heç bir dəqiqəni buraxmayacaq.",
        "İşdən çıxırsınız" to "Əksinə: əvvəl çıxışda Face-ID-dən keçin, yalnız bundan sonra «Növbəni bitir» basın.",
        "Taymer həmişə yanınızdadır" to "Tətbiqi bağlasanız belə, vaxt bildiriş panelində görünür. Növbə zamanı «Narahat etməyin» açılır ki, heç nə diqqətinizi yayındırmasın.",
        "Basmağı unutdunuz?" to "Problem deyil: «Tarixçə» bölməsində növbəyə toxunub vaxtı düzəldin. Taymeri gec açmısınızsa — «✎ Başlama» basın.",
        "Cədvəli yazın" to "«Cədvəl» bölməsində yaxın günlərin növbələrini qeyd edin. Tətbiq əvvəlcədən xatırladacaq və nə qədər qazanacağınızı göstərəcək.",
    ),
    reportTitle = "Şəkil hesabat",
    last7 = "7 gün",
    last14 = "14 gün",
    monthShort = "Ay",
    customRange = "Seçim",
    from = "Başlanğıc",
    to = "Son",
    max31 = "31 gündən çox ola bilməz — dövr qısaldıldı",
    download = "Yüklə",
    savedGallery = "Qalereyada «Ucet smen» qovluğuna saxlanıldı",
    saveFailed = "Saxlamaq alınmadı",
    themeLight = "İşıqlı",
    themeDark = "Tünd",
    csvTable = "Cədvəl (CSV)",
    close = "Bağla",
).apply {
    shiftsWord = { n -> "$n növbə" }
    monthsDat = listOf("yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avqust", "sentyabr", "oktyabr", "noyabr", "dekabr")
    recapReady = { "$it ayının yekunları hazırdır" }
    recapCardSub = { m, h, n -> "$m ₼ · $h · $n — ayın necə keçdiyinə baxın" }
    recapHeader = { "$it yekunları" }
    recapHello = { n, m -> if (n.isBlank()) "$m başa çatdı" else "$n, $m başa çatdı" }
    workedLabel = "Bu ay işlədiniz"
    shiftsAvg = { n, a -> "$n · orta $a" }
    andEarned = "və qazandınız"
    vsPrev = { d, pct, mi -> "${listOf("yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avqust", "sentyabr", "oktyabr", "noyabr", "dekabr")[mi]} ilə müqayisədə $d ₼ ($pct)" }
    timeAtWork = "İşdə keçən vaxt"
    goalOf = { "$it s hədəfin" }
    goalOverBy = { "hədəf $it artıq yerinə yetirildi" }
    goalShortBy = { "hədəfə $it çatmadı" }
    nightShiftsLabel = "Gecə növbəsi"
    recordsLabel = "Ayın rekordları"
    recordsTitle = { "$it rəqəmlərdə" }
    longestShift = "Ən uzun növbə"
    busiestWeek = "Ən gərgin həftə"
    bySchedule = "Cədvələ uyğun"
    keptOf = { k, t -> "$t növbədən $k-i vaxtında" }
    mostStart = "Ən çox başladığınız vaxt"
    atTime = { "saat $it" }
    commentsLabel = "Tətbiqin şərhi"
    noticed = "Nəyi gördük"
    cGoalOver = { "Hədəf $it artıq yerinə yetirildi — əla temp!" }
    cGoalShort = { "Hədəfə $it çatmadı. Gələn ay alınacaq!" }
    cMore = { "Keçən aydan $it ₼ çox qazandınız." }
    cLess = { "Bu ay keçən aydan $it ₼ az alındı." }
    cLong = { n, norm -> "$norm saatdan uzun növbə: $n — istirahət etməyi unutmayın." }
    cNight = { "Gecə növbəsi: $it — yuxu rejiminizi qoruyun." }
    cForecast = { "Gələn ay eyni tempdə keçsə, təxminən $it ₼ qazanacaqsınız." }
    cFirst = "Bu, tətbiqdə ilk ayınızdır — sonra müqayisə etmək olacaq."
    doneBtn = "Hazır"
    monthRecap = "Ayın yekunları"
    weOnIphone = "iPhone-da da"
    iphTitle = "İndi iPhone-da da"
    iphSub = "iPhone olan həmkarlarla paylaşın"
    iphScan = "iPhone kamerasını koda tutun"
    iphScanSub = "Keçid Safari-də açılacaq — sonra aşağıdakı addımlar"
    iphStep1 = "Keçidi məhz Safari-də açın"
    iphStep2 = "«Paylaş» → «Əsas ekrana əlavə et» basın"
    iphStep3 = "Hazırdır — ekrandakı ikondan açın"
    copy = "Kopyala"
    linkCopied = "Keçid kopyalandı"
    sendLink = "Keçidi həmkara göndər"
    iphNote = "iPhone-da məlumatlar ayrıca saxlanılır: bu telefondakı növbələr ora köçmür."
    calcTitle = "Saat kalkulyatoru"
    calcModes = listOf("Növbə", "Topla", "Hədəf")
    calcHint = "Gəliş və çıxış vaxtını yazın — saatlar özü hesablanacaq"
    addShiftCalc = "Növbə əlavə et"
    totalFor = { "Cəmi: $it" }
    earnings = "Qazanc"
    normTotal = { "Norma $it" }
    overBy = { "normadan artıq +$it" }
    underBy = { "normaya qədər −$it" }
    saveToHistory = "Tarixçəyə yaz"
    saveHistTitle = "Hansı tarixdən yazılsın?"
    saveHistText = "Növbələr seçilmiş tarixdən başlayaraq gündə bir yazılacaq."
    savedToHistory = "Tarixçəyə yazıldı"
    sumHint = "Bir neçə vaxt aralığını toplayın"
    addRow = "Əlavə et"
    totalWord = "Cəmi"
    goalHint = "Bu məbləği qazanmaq üçün nə qədər işləmək lazımdır"
    needAtRate = { "$it ₼ dərəcə ilə işləmək lazımdır" }
    shiftsOf = { n, norm -> "≈ $n, hər biri $norm saat" }
    inYourPace = { "Sizin tempinizlə — təxminən $it günə" }
    decimalH = { "onluqda $it saat" }
}

fun stringsFor(code: String): Strings = if (code == "az") AZ else RU
fun timeStr(h: Int, m: Int) = "${pad2(h)}:${pad2(m)}"
