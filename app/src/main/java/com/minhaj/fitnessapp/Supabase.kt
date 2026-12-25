package com.minhaj.fitnessapp

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ---------------------------------------------------------------------------
// Supabase backend client (plain HttpURLConnection + org.json, no SDK).
// The publishable key is a public client key; row-level security on every
// table restricts each user to their own rows via the access token.
// ---------------------------------------------------------------------------

private const val SUPABASE_URL = "https://skoopwblgcyqduuwphyi.supabase.co"
private const val SUPABASE_PUBLISHABLE_KEY =
    "sb_publishable_mzfrE4dcxofrG0nZtwkdkQ_GAGnKqpp"

private const val SB_AUTH_PREFS = "auth"

object SupabaseSync {

    // ---- Session ----

    fun hasSession(context: Context): Boolean =
        !session(context).first.isNullOrBlank()

    private fun session(context: Context): Triple<String?, String?, String?> {
        val prefs = context.getSharedPreferences(SB_AUTH_PREFS, Context.MODE_PRIVATE)
        return Triple(
            prefs.getString("access_token", null),
            prefs.getString("refresh_token", null),
            prefs.getString("user_id", null)
        )
    }

    private fun saveSession(context: Context, json: JSONObject) {
        val user = json.optJSONObject("user")
        context.getSharedPreferences(SB_AUTH_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("logged_in", true)
            .putString("access_token", json.optString("access_token"))
            .putString("refresh_token", json.optString("refresh_token"))
            .putString("user_id", user?.optString("id") ?: "")
            .putString("email", user?.optString("email") ?: "")
            .putLong(
                "expires_at",
                System.currentTimeMillis() / 1000 + json.optLong("expires_in", 3600)
            )
            .apply()
    }

    fun clearSession(context: Context) {
        context.getSharedPreferences(SB_AUTH_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("logged_in", false)
            .remove("access_token")
            .remove("refresh_token")
            .remove("user_id")
            .remove("email")
            .remove("expires_at")
            .apply()
    }

    /** Best-effort server logout, then always clears the local session. */
    fun logout(context: Context) {
        val (accessToken, _, _) = session(context)
        clearSession(context)
        if (!accessToken.isNullOrBlank()) {
            Thread {
                runCatching {
                    request(
                        "POST", "/auth/v1/logout", JSONObject(),
                        accessToken = accessToken
                    )
                }
            }.start()
        }
    }

    // ---- Email + password auth ----

    fun signUp(
        context: Context,
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) = authRequest(context, "/auth/v1/signup", email, password, true, onResult)

    fun signIn(
        context: Context,
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) = authRequest(
        context, "/auth/v1/token?grant_type=password", email, password, false, onResult
    )

    private fun authRequest(
        context: Context,
        path: String,
        email: String,
        password: String,
        isSignUp: Boolean,
        onResult: (Boolean, String?) -> Unit
    ) {
        Thread {
            val (code, body) = runCatching {
                request(
                    "POST", path,
                    JSONObject().put("email", email).put("password", password)
                )
            }.getOrElse { -1 to "" }
            if (code in 200..299) {
                val json = runCatching { JSONObject(body) }.getOrNull()
                if (json != null && json.optString("access_token").isNotBlank()) {
                    saveSession(context, json)
                    // Pull + merge server data, then push local data up,
                    // before the UI moves on (so onboarding state is right).
                    runCatching { pullAndMerge(context) }
                    runCatching { pushAllNow(context) }
                    postToMain { onResult(true, null) }
                    return@Thread
                }
                // Signup succeeded but no session: email confirmation is on.
                postToMain {
                    onResult(
                        false,
                        "Account created, but email confirmation is still on. " +
                            "Check your inbox to confirm, or turn off " +
                            "\"Confirm email\" in Supabase Authentication settings."
                    )
                }
                return@Thread
            }
            postToMain {
                onResult(
                    false,
                    if (code == -1) {
                        "No connection. Check your internet and try again."
                    } else {
                        friendlyError(
                            body,
                            if (isSignUp) "Could not create the account."
                            else "Could not log in. Check your email and password."
                        )
                    }
                )
            }
        }.start()
    }


    // ---- Google OAuth (browser + deep-link callback) ----

    fun googleAuthorizeUrl(): String =
        "$SUPABASE_URL/auth/v1/authorize?provider=google" +
            "&redirect_to=fitnessapp://auth-callback"

    /**
     * Handle fitnessapp://auth-callback#access_token=...&refresh_token=...
     * (or #error=...&error_description=...). Fetches the user, saves the
     * session, then pull/merge + push sync like email login.
     */
    fun handleOAuthCallback(
        context: Context,
        callbackUrl: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val params = parseCallbackParams(callbackUrl)
        val error = params["error_description"] ?: params["error"]
        if (!error.isNullOrBlank()) {
            onResult(false, friendlyOAuthError(error))
            return
        }
        val accessToken = params["access_token"]
        if (accessToken.isNullOrBlank()) {
            onResult(false, "Google sign-in did not complete. Try again.")
            return
        }
        Thread {
            val (code, body) = runCatching {
                request("GET", "/auth/v1/user", null, accessToken = accessToken)
            }.getOrElse { -1 to "" }
            val user = if (code in 200..299) {
                runCatching { JSONObject(body) }.getOrNull()
            } else null
            if (user == null || user.optString("id").isBlank()) {
                postToMain {
                    onResult(
                        false,
                        if (code == -1) {
                            "No connection. Check your internet and try again."
                        } else {
                            "Google sign-in failed. Try again."
                        }
                    )
                }
                return@Thread
            }
            val sessionJson = JSONObject()
                .put("access_token", accessToken)
                .put("refresh_token", params["refresh_token"] ?: "")
                .put("expires_in", params["expires_in"]?.toLongOrNull() ?: 3600)
                .put("user", user)
            saveSession(context, sessionJson)
            runCatching { pullAndMerge(context) }
            runCatching { pushAllNow(context) }
            postToMain { onResult(true, null) }
        }.start()
    }

    private fun parseCallbackParams(url: String): Map<String, String> {
        val params = mutableMapOf<String, String>()
        val fragment = url.substringAfter('#', "")
        val query = url.substringBefore('#').substringAfter('?', "")
        listOf(query, fragment).forEach { part ->
            part.split('&').forEach { pair ->
                val key = pair.substringBefore('=', "")
                if (key.isNotBlank()) {
                    params[key] = runCatching {
                        URLDecoder.decode(pair.substringAfter('=', ""), "UTF-8")
                    }.getOrDefault(pair.substringAfter('=', ""))
                }
            }
        }
        return params
    }

    private fun friendlyOAuthError(error: String): String = when {
        error.contains("access_denied", ignoreCase = true) ||
            error.contains("cancel", ignoreCase = true) ->
            "Google sign-in was cancelled."
        error.contains("provider", ignoreCase = true) &&
            error.contains("not enabled", ignoreCase = true) ->
            "Google sign-in is not enabled yet. Use your email for now."
        else -> "Google sign-in failed: $error"
    }

    // ---- Sync entry points (best-effort, never block the UI) ----

    /** Push all local data up. Safe to call after any local change. */
    fun pushAll(context: Context) {
        if (!hasSession(context)) return
        val appContext = context.applicationContext
        Thread { runCatching { pushAllNow(appContext) } }.start()
    }

    /** Retry sync on launch: pull + merge, then push. */
    fun syncOnLaunch(context: Context) {
        if (!hasSession(context)) return
        val appContext = context.applicationContext
        Thread {
            runCatching { pullAndMerge(appContext) }
            runCatching { pushAllNow(appContext) }
        }.start()
    }

    // ---- Push ----

    private fun pushAllNow(context: Context) {
        val (_, _, userId) = session(context)
        if (userId.isNullOrBlank()) return
        upsert(context, "profiles", "id", JSONArray().put(profileJson(context, userId)))

        val weightRows = JSONArray()
        loadWeightLog(context).forEach { entry ->
            weightRows.put(
                JSONObject()
                    .put("user_id", userId)
                    .put("log_date", entry.date.toString())
                    .put("weight_kg", entry.kg)
            )
        }
        if (weightRows.length() > 0) {
            upsert(context, "weight_logs", "user_id,log_date", weightRows)
        }

        val workoutRows = JSONArray()
        loadWorkoutCompletions(context).forEach { (date, minutes) ->
            workoutRows.put(
                JSONObject()
                    .put("user_id", userId)
                    .put("log_date", date.toString())
                    .put("duration_min", minutes)
            )
        }
        if (workoutRows.length() > 0) {
            upsert(context, "workout_logs", "user_id,log_date", workoutRows)
        }

        val mealRows = JSONArray()
        loadMealLogMap(context).forEach { (date, meals) ->
            mealRows.put(
                JSONObject()
                    .put("user_id", userId)
                    .put("log_date", date)
                    .put("meals", meals)
            )
        }
        if (mealRows.length() > 0) {
            upsert(context, "meal_logs", "user_id,log_date", mealRows)
        }

        val workoutPrefs = context.getSharedPreferences("workout", Context.MODE_PRIVATE)
        val planJson = JSONObject()
            .put("exists", workoutPrefs.getBoolean("exists", false))
            .put("day1", workoutPrefs.getString("day1", "") ?: "")
            .put("day2", workoutPrefs.getString("day2", "") ?: "")
            .put("day3", workoutPrefs.getString("day3", "") ?: "")
        upsert(
            context, "custom_plans", "user_id",
            JSONArray().put(
                JSONObject()
                    .put("user_id", userId)
                    .put("plan_json", planJson.toString())
                    .put("active", workoutPrefs.getBoolean("active", false))
            )
        )
    }

    private fun profileJson(context: Context, userId: String): JSONObject {
        val prefs = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)
        val json = JSONObject()
            .put("id", userId)
            .put("onboarding_completed", prefs.getBoolean("completed", false))
        prefs.getString("display_name", null)?.let { json.put("display_name", it) }
        prefs.getString("gender", null)?.let { json.put("gender", it) }
        prefs.getString("dob", null)?.let { dob ->
            runCatching {
                LocalDate.parse(
                    dob.trim(),
                    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
                )
            }.getOrNull()?.let { json.put("dob", it.toString()) }
        }
        if (prefs.contains("height_cm")) json.put("height_cm", prefs.getInt("height_cm", 178))
        if (prefs.contains("weight_kg")) json.put("weight_kg", prefs.getInt("weight_kg", 72))
        prefs.getString("goal", null)?.let { json.put("goal", it) }
        if (prefs.contains("target_kg")) json.put("target_kg", prefs.getInt("target_kg", 76))
        prefs.getString("level", null)?.let { json.put("fitness_level", it) }
        prefs.getString("location", null)?.let { json.put("workout_location", it) }
        if (prefs.contains("frequency")) json.put("frequency", prefs.getInt("frequency", 4))
        if (prefs.contains("duration_min")) {
            json.put("duration_min", prefs.getInt("duration_min", 40))
        }
        prefs.getString("meal_plan", null)?.let { json.put("meal_plan", it) }
        prefs.getString("allergies", null)?.let { json.put("allergies", it) }
        return json
    }

    // ---- Pull + merge (server wins for profile, logs union by date) ----

    private fun pullAndMerge(context: Context) {
        val (_, _, userId) = session(context)
        if (userId.isNullOrBlank()) return

        select(context, "profiles", "id=eq.$userId")?.optJSONObject(0)?.let { row ->
            val editor = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE).edit()
            fun str(column: String, key: String) {
                if (!row.isNull(column)) {
                    row.optString(column).takeIf { it.isNotBlank() }
                        ?.let { editor.putString(key, it) }
                }
            }
            fun int(column: String, key: String) {
                if (!row.isNull(column)) editor.putInt(key, row.optInt(column))
            }
            str("display_name", "display_name")
            str("gender", "gender")
            if (!row.isNull("dob")) {
                runCatching { LocalDate.parse(row.optString("dob")) }.getOrNull()?.let {
                    editor.putString(
                        "dob",
                        it.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH))
                    )
                }
            }
            int("height_cm", "height_cm")
            if (!row.isNull("weight_kg")) {
                editor.putInt("weight_kg", row.optDouble("weight_kg").toInt())
            }
            str("goal", "goal")
            if (!row.isNull("target_kg")) {
                editor.putInt("target_kg", row.optDouble("target_kg").toInt())
            }
            str("fitness_level", "level")
            str("workout_location", "location")
            int("frequency", "frequency")
            int("duration_min", "duration_min")
            str("meal_plan", "meal_plan")
            str("allergies", "allergies")
            if (row.optBoolean("onboarding_completed", false)) {
                editor.putBoolean("completed", true)
            }
            // Keep the Home goal badge in step with the synced goal.
            val goal = if (!row.isNull("goal")) row.optString("goal") else null
            if (!goal.isNullOrBlank()) {
                editor.putString(
                    "home_goal",
                    when (goal) {
                        "Lose weight" -> "Weight Loss"
                        "Gain weight" -> "Weight Gain"
                        "Maintain weight" -> "Maintain Weight"
                        else -> "Muscle Gain"
                    }
                )
            }
            editor.apply()
        }

        select(context, "weight_logs", "user_id=eq.$userId")?.let { rows ->
            val merged = loadWeightLog(context).associateBy { it.date }.toMutableMap()
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val date = runCatching {
                    LocalDate.parse(row.optString("log_date"))
                }.getOrNull() ?: continue
                merged[date] = WeightEntry(date, row.optDouble("weight_kg").toInt())
            }
            saveWeightLogEntries(context, merged.values.sortedBy { it.date })
        }

        select(context, "workout_logs", "user_id=eq.$userId")?.let { rows ->
            val merged = loadWorkoutCompletions(context).toMutableMap()
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val date = runCatching {
                    LocalDate.parse(row.optString("log_date"))
                }.getOrNull() ?: continue
                merged[date] = row.optInt("duration_min")
            }
            context.getSharedPreferences("activity", Context.MODE_PRIVATE).edit()
                .putString(
                    "workout_completions",
                    merged.entries.sortedBy { it.key }
                        .joinToString(",") { "${it.key}:${it.value}" }
                )
                .apply()
        }

        select(context, "meal_logs", "user_id=eq.$userId")?.let { rows ->
            val merged = loadMealLogMap(context).toMutableMap()
            for (i in 0 until rows.length()) {
                val row = rows.optJSONObject(i) ?: continue
                val date = row.optString("log_date")
                if (date.isBlank()) continue
                val serverMeals = row.optString("meals")
                val localMeals = merged[date].orEmpty()
                merged[date] = (localMeals.split(",") + serverMeals.split(","))
                    .map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    .joinToString(",")
            }
            saveMealLogMap(context, merged)
        }

        select(context, "custom_plans", "user_id=eq.$userId")?.optJSONObject(0)?.let { row ->
            val plan = runCatching { JSONObject(row.optString("plan_json")) }.getOrNull()
                ?: return@let
            val editor = context.getSharedPreferences("workout", Context.MODE_PRIVATE).edit()
            if (plan.optBoolean("exists", false)) {
                editor.putBoolean("exists", true)
                    .putBoolean("active", row.optBoolean("active", false))
                    .putString("day1", plan.optString("day1"))
                    .putString("day2", plan.optString("day2"))
                    .putString("day3", plan.optString("day3"))
            } else {
                editor.remove("exists").remove("active")
                    .remove("day1").remove("day2").remove("day3")
            }
            editor.apply()
        }
    }

    // ---- Meal log map ("daily" prefs: date -> "Breakfast,Lunch") ----

    fun loadMealLogMap(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences("daily", Context.MODE_PRIVATE)
        val raw = prefs.getString("meal_logs_json", null)
        val map = mutableMapOf<String, String>()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val json = JSONObject(raw)
                json.keys().forEach { date -> map[date] = json.optString(date) }
            }
        }
        // Fold in today's completed meals / logged dates from older versions.
        val mealsDate = prefs.getString("meals_date", null)
        val completed = prefs.getString("completed_meals", "").orEmpty()
        if (!mealsDate.isNullOrBlank() && completed.isNotBlank()) {
            map[mealsDate] = (map[mealsDate].orEmpty().split(",") + completed.split(","))
                .map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(",")
        }
        prefs.getString("meal_log_dates", "").orEmpty()
            .split(",").map { it.trim() }.filter { it.isNotBlank() }
            .forEach { date -> if (date !in map) map[date] = "" }
        return map
    }

    fun saveMealLogMap(context: Context, map: Map<String, String>) {
        val json = JSONObject()
        map.forEach { (date, meals) -> json.put(date, meals) }
        val today = LocalDate.now().toString()
        val editor = context.getSharedPreferences("daily", Context.MODE_PRIVATE).edit()
            .putString("meal_logs_json", json.toString())
            .putString("meal_log_dates", map.keys.sorted().joinToString(","))
        map[today]?.let { meals ->
            editor.putString("meals_date", today).putString("completed_meals", meals)
        }
        editor.apply()
    }

    // ---- HTTP ----

    private fun upsert(
        context: Context,
        table: String,
        onConflict: String,
        rows: JSONArray
    ) {
        restRequest(
            context, "POST",
            "/rest/v1/$table?on_conflict=$onConflict",
            rows.toString(),
            extraHeaders = mapOf(
                "Prefer" to "resolution=merge-duplicates,return=minimal"
            )
        )
    }

    private fun select(context: Context, table: String, filter: String): JSONArray? {
        val (code, body) = restRequest(
            context, "GET", "/rest/v1/$table?select=*&$filter", null
        )
        if (code !in 200..299) return null
        return runCatching { JSONArray(body) }.getOrNull()
    }

    /** Authenticated PostgREST call; refreshes the token once on 401. */
    private fun restRequest(
        context: Context,
        method: String,
        path: String,
        body: String?,
        extraHeaders: Map<String, String> = emptyMap()
    ): Pair<Int, String> {
        val (accessToken, _, _) = session(context)
        if (accessToken.isNullOrBlank()) return -1 to ""
        var result = request(
            method, path, body?.let { RawJson(it) },
            accessToken = accessToken, extraHeaders = extraHeaders
        )
        if (result.first == 401 && refreshSession(context)) {
            val (newToken, _, _) = session(context)
            if (!newToken.isNullOrBlank()) {
                result = request(
                    method, path, body?.let { RawJson(it) },
                    accessToken = newToken, extraHeaders = extraHeaders
                )
            }
        }
        return result
    }

    private fun refreshSession(context: Context): Boolean {
        val (_, refreshToken, _) = session(context)
        if (refreshToken.isNullOrBlank()) return false
        val (code, body) = runCatching {
            request(
                "POST", "/auth/v1/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", refreshToken)
            )
        }.getOrElse { return false }
        if (code !in 200..299) return false
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return false
        if (json.optString("access_token").isBlank()) return false
        saveSession(context, json)
        return true
    }

    private class RawJson(val text: String)

    private fun request(
        method: String,
        path: String,
        body: Any?,
        accessToken: String? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): Pair<Int, String> {
        val connection = URL(SUPABASE_URL + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty("apikey", SUPABASE_PUBLISHABLE_KEY)
            connection.setRequestProperty(
                "Authorization",
                "Bearer " + (accessToken ?: SUPABASE_PUBLISHABLE_KEY)
            )
            extraHeaders.forEach { (key, value) ->
                connection.setRequestProperty(key, value)
            }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                val text = when (body) {
                    is RawJson -> body.text
                    else -> body.toString()
                }
                OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use {
                    it.write(text)
                }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return code to text
        } finally {
            connection.disconnect()
        }
    }

    private fun friendlyError(body: String, fallback: String): String {
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return fallback
        val message = listOf("msg", "message", "error_description", "error")
            .firstNotNullOfOrNull { key ->
                json.optString(key).takeIf { it.isNotBlank() }
            } ?: return fallback
        return when {
            message.contains("invalid login credentials", ignoreCase = true) ->
                "Wrong email or password. Try again."
            message.contains("already registered", ignoreCase = true) ||
                message.contains("already exists", ignoreCase = true) ->
                "This email already has an account. Log in instead."
            message.contains("password", ignoreCase = true) &&
                (message.contains("least", ignoreCase = true) ||
                    message.contains("weak", ignoreCase = true) ||
                    message.contains("short", ignoreCase = true)) ->
                "Password is too weak. Use at least 6 characters."
            message.contains("email not confirmed", ignoreCase = true) ->
                "Email not confirmed yet. Check your inbox, or turn off " +
                    "\"Confirm email\" in Supabase Authentication settings."
            message.contains("rate", ignoreCase = true) ->
                "Too many attempts. Wait a minute and try again."
            message.contains("signups not allowed", ignoreCase = true) ->
                "No account found for this email. Sign up first."
            else -> message
        }
    }

    private fun postToMain(block: () -> Unit) {
        Handler(Looper.getMainLooper()).post(block)
    }
}
