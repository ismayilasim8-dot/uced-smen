package az.ucetsmen.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Single source of truth. Everything is stored in one small JSON file on the phone. */
object Repo {
    private lateinit var file: File
    private var loaded = false

    var data by mutableStateOf(AppData())
        private set

    @Synchronized
    fun init(context: Context) {
        if (loaded) return
        file = File(context.filesDir, "data.json")
        data = runCatching { if (file.exists()) parse(JSONObject(file.readText())) else AppData() }
            .getOrElse { AppData() }
        loaded = true
    }

    /** Re-read from disk (used by receivers that run while the UI may be alive). */
    @Synchronized
    fun reload(context: Context) {
        loaded = false
        init(context)
    }

    @Synchronized
    private fun update(block: (AppData) -> AppData) {
        data = block(data)
        val tmp = File(file.parentFile, "data.json.tmp")
        tmp.writeText(toJson(data).toString())
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText()); tmp.delete()
        }
    }

    // ---------- profile & settings ----------
    fun setProfile(p: Profile) = update { it.copy(profile = p) }
    fun setSettings(f: (Settings) -> Settings) = update { it.copy(settings = f(it.settings)) }

    /** Helper -> crew after 3 months. Returns true when the transition just happened. */
    fun checkPromotion(today: LocalDate = LocalDate.now()): Boolean {
        val p = data.profile
        val day = p.promotionDay ?: return false
        if (p.position != Position.HELPER || today.isBefore(day)) return false
        update { d ->
            d.copy(
                profile = p.copy(position = Position.CREW),
                settings = d.settings.copy(promotionShown = false),
                shifts = d.shifts.map { s -> if (s.running) s.copy(rate = Position.CREW.rate) else s },
            )
        }
        return true
    }

    // ---------- shifts ----------
    fun startShift(at: Long = System.currentTimeMillis(), manual: Boolean = false): Shift {
        data.current?.let { return it }
        val s = Shift(id = newId(), start = at, end = null, manual = manual, rate = data.profile.position.rate)
        update { it.copy(shifts = it.shifts + s) }
        return s
    }

    fun endShift(at: Long = System.currentTimeMillis()) {
        val cur = data.current ?: return
        update { d -> d.copy(shifts = d.shifts.map { if (it.id == cur.id) it.copy(end = maxOf(at, it.start)) else it }) }
    }

    fun upsert(shift: Shift) = update { d ->
        val exists = d.shifts.any { it.id == shift.id }
        d.copy(shifts = if (exists) d.shifts.map { if (it.id == shift.id) shift else it } else d.shifts + shift)
    }

    fun delete(id: Long) = update { d -> d.copy(shifts = d.shifts.filterNot { it.id == id }) }

    // ---------- schedule ----------
    /** One plan per day: saving a plan for a day replaces the previous one. */
    fun savePlan(plan: Plan) = update { d ->
        d.copy(plans = d.plans.filterNot { it.id == plan.id || it.day == plan.day } + plan)
    }

    fun deletePlan(id: Long) = update { d -> d.copy(plans = d.plans.filterNot { it.id == id }) }

    /** Remove plans older than 60 days so the file stays small. */
    fun prunePlans() {
        val limit = LocalDate.now().minusDays(60).toEpochDay()
        if (data.plans.any { it.day < limit }) update { d -> d.copy(plans = d.plans.filter { it.day >= limit }) }
    }

    fun newId(): Long {
        var id = System.currentTimeMillis()
        while (data.shifts.any { it.id == id } || data.plans.any { it.id == id }) id++
        return id
    }

    // ---------- json ----------
    private fun toJson(d: AppData) = JSONObject().apply {
        put("v", 1)
        put("profile", JSONObject().apply {
            put("name", d.profile.name); put("surname", d.profile.surname)
            put("position", d.profile.position.name)
            d.profile.workStartDay?.let { put("workStartDay", it) }
        })
        put("settings", JSONObject().apply {
            val s = d.settings
            put("lang", s.lang); put("goalHours", s.goalHours); put("normHours", s.normHours)
            put("reminderHours", s.reminderHours); put("updateSnoozeUntil", s.updateSnoozeUntil)
            put("skippedVersion", s.skippedVersion); put("batteryHintShown", s.batteryHintShown)
            put("promotionShown", s.promotionShown)
            put("dndEnabled", s.dndEnabled); put("dndByApp", s.dndByApp)
            put("tutorialDone", s.tutorialDone); put("planRemindMin", s.planRemindMin)
            put("lateRemind", s.lateRemind)
        })
        put("plans", JSONArray().apply {
            d.plans.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id); put("day", p.day); put("startMin", p.startMin)
                    put("endMin", p.endMin); put("note", p.note)
                })
            }
        })
        put("shifts", JSONArray().apply {
            d.shifts.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("start", s.start); s.end?.let { put("end", it) }
                    put("note", s.note); put("manual", s.manual); put("rate", s.rate)
                })
            }
        })
    }

    private fun parse(o: JSONObject): AppData {
        val p = o.optJSONObject("profile") ?: JSONObject()
        val s = o.optJSONObject("settings") ?: JSONObject()
        val arr = o.optJSONArray("shifts") ?: JSONArray()
        val plansArr = o.optJSONArray("plans") ?: JSONArray()
        val def = Settings()
        return AppData(
            profile = Profile(
                name = p.optString("name"), surname = p.optString("surname"),
                position = Position.of(p.optString("position")),
                workStartDay = if (p.has("workStartDay")) p.optLong("workStartDay") else null,
            ),
            settings = Settings(
                lang = s.optString("lang"),
                goalHours = s.optInt("goalHours", def.goalHours),
                normHours = s.optInt("normHours", def.normHours),
                reminderHours = s.optInt("reminderHours", def.reminderHours),
                updateSnoozeUntil = s.optLong("updateSnoozeUntil"),
                skippedVersion = s.optString("skippedVersion"),
                batteryHintShown = s.optBoolean("batteryHintShown"),
                promotionShown = s.optBoolean("promotionShown", true),
                dndEnabled = s.optBoolean("dndEnabled", true),
                dndByApp = s.optBoolean("dndByApp", false),
                tutorialDone = s.optBoolean("tutorialDone", false),
                planRemindMin = s.optInt("planRemindMin", def.planRemindMin),
                lateRemind = s.optBoolean("lateRemind", true),
            ),
            plans = (0 until plansArr.length()).mapNotNull { i ->
                val j = plansArr.optJSONObject(i) ?: return@mapNotNull null
                Plan(
                    id = j.optLong("id"), day = j.optLong("day"),
                    startMin = j.optInt("startMin"), endMin = j.optInt("endMin"), note = j.optString("note"),
                )
            },
            shifts = (0 until arr.length()).mapNotNull { i ->
                val j = arr.optJSONObject(i) ?: return@mapNotNull null
                Shift(
                    id = j.optLong("id"), start = j.optLong("start"),
                    end = if (j.has("end")) j.optLong("end") else null,
                    note = j.optString("note"), manual = j.optBoolean("manual"),
                    rate = j.optDouble("rate", Position.CREW.rate),
                )
            },
        )
    }
}
