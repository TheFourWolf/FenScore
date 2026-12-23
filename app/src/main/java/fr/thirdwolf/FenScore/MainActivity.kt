/*
 * Copyright 2026 ThirdWolf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package fr.thirdwolf.FenScore

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import fr.thirdwolf.FenScore.databinding.ActivityMainBinding
import fr.thirdwolf.FenScore.databinding.BottomSheetMenuBinding
import fr.thirdwolf.FenScore.databinding.DialogPeriodBinding
import fr.thirdwolf.FenScore.databinding.DialogPourQuiBinding
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TICK_INTERVAL_MS = 30L
        private const val TEN_SECONDS_MS = 10_000L
        private const val DEFAULT_TIME_MILLIS = 3 * 60 * 1000L
        private const val PREFS_NAME = "escrime_score_state"
        private const val KEY_SCORE_LEFT = "scoreLeft"
        private const val KEY_SCORE_RIGHT = "scoreRight"
        private const val KEY_TIME_LEFT_MILLIS = "timeLeftMillis"
        private const val KEY_IS_RED_ON_LEFT = "isRedOnLeft"
        private const val KEY_ACTIVE_PRIORITY = "activePriority"
        private const val KEY_SAVED_DURATION_MILLIS = "savedDurationMillis"
        private const val KEY_CARD_LEFT_WHITE = "cardLeftWhite"
        private const val KEY_CARD_LEFT_YELLOW = "cardLeftYellow"
        private const val KEY_CARD_LEFT_RED = "cardLeftRed"
        private const val KEY_CARD_LEFT_BLACK = "cardLeftBlack"
        private const val KEY_CARD_RIGHT_WHITE = "cardRightWhite"
        private const val KEY_CARD_RIGHT_YELLOW = "cardRightYellow"
        private const val KEY_CARD_RIGHT_RED = "cardRightRed"
        private const val KEY_CARD_RIGHT_BLACK = "cardRightBlack"
        private const val KEY_CURRENT_PERIOD = "currentPeriod"
        private const val KEY_WEAPON = "weapon"
        private const val KEY_PERIOD_SNAPSHOTS = "periodSnapshots"
        private const val KEY_NAME_RED = "name_red"
        private const val KEY_NAME_GREEN = "name_green"
        private const val KEY_SOUND_ENABLED = "sound_vibration_enabled"
    }

    private data class PeriodSnapshot(
        val scoreLeft: Int,
        val scoreRight: Int,
        val timeLeftMillis: Long,
        val activePriority: String?,
        val cardLeftWhite: Boolean,
        val cardLeftYellow: Boolean,
        val cardLeftRed: Boolean,
        val cardLeftBlack: Boolean,
        val cardRightWhite: Boolean,
        val cardRightYellow: Boolean,
        val cardRightRed: Boolean,
        val cardRightBlack: Boolean
    )

    private lateinit var binding: ActivityMainBinding

    // Timer
    private var timeLeftMillis = DEFAULT_TIME_MILLIS
    private var savedDurationMillis = DEFAULT_TIME_MILLIS
    private var countDownTimer: CountDownTimer? = null
    private var isRunning = false

    // Scores
    private var scoreLeft = 0
    private var scoreRight = 0

    // Priority
    private var activePriority: String? = null

    // Side
    private var isRedOnLeft = true

    // Period
    private var currentPeriod = 1
    private val periodSnapshots = mutableMapOf<Int, PeriodSnapshot>()

    // Weapon
    private var currentWeapon = "foil"

    // Fencer names (custom, tied to color, not to side)
    private var nameRed = ""
    private var nameGreen = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        loadState()
        setupTimer()
        setupScores()
        updateScores()
        setupPriority()
        updatePriorityViews()
        setupSideSwap()
        setupCards()
        setupPeriodDialog()
        updatePeriodText()
        setupDoubleTouch()
        applyWeaponRules()
        setupHeaderNotImplemented()
        binding.btnNotImplemented.visibility =
            if (BuildConfig.DEBUG) View.VISIBLE else View.GONE
    }

    override fun onPause() {
        super.onPause()
        saveState()
    }

    override fun onDestroy() {
        countDownTimer?.cancel()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentWeapon = prefs.getString(KEY_WEAPON, currentWeapon) ?: currentWeapon
        nameRed = prefs.getString(KEY_NAME_RED, "") ?: ""
        nameGreen = prefs.getString(KEY_NAME_GREEN, "") ?: ""
        applyWeaponRules()
        applySideColors()
    }

    // Save / restore
    private fun loadState() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        scoreLeft = prefs.getInt(KEY_SCORE_LEFT, scoreLeft)
        scoreRight = prefs.getInt(KEY_SCORE_RIGHT, scoreRight)
        timeLeftMillis = prefs.getLong(KEY_TIME_LEFT_MILLIS, timeLeftMillis)
        savedDurationMillis = prefs.getLong(KEY_SAVED_DURATION_MILLIS, savedDurationMillis)
        isRedOnLeft = prefs.getBoolean(KEY_IS_RED_ON_LEFT, isRedOnLeft)
        activePriority = prefs.getString(KEY_ACTIVE_PRIORITY, null)
        isRunning = false

        binding.cardLeftWhite.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_WHITE, false)) View.VISIBLE else View.INVISIBLE
        binding.cardLeftYellow.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_YELLOW, false)) View.VISIBLE else View.INVISIBLE
        binding.cardLeftRed.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_RED, false)) View.VISIBLE else View.INVISIBLE
        binding.cardLeftBlack.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_BLACK, false)) View.VISIBLE else View.INVISIBLE
        binding.cardRightWhite.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_WHITE, false)) View.VISIBLE else View.INVISIBLE
        binding.cardRightYellow.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_YELLOW, false)) View.VISIBLE else View.INVISIBLE
        binding.cardRightRed.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_RED, false)) View.VISIBLE else View.INVISIBLE
        binding.cardRightBlack.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_BLACK, false)) View.VISIBLE else View.INVISIBLE

        currentPeriod = prefs.getInt(KEY_CURRENT_PERIOD, 1)
        deserializeSnapshots(prefs.getString(KEY_PERIOD_SNAPSHOTS, "") ?: "")
        currentWeapon = prefs.getString(KEY_WEAPON, currentWeapon) ?: currentWeapon
        nameRed = prefs.getString(KEY_NAME_RED, "") ?: ""
        nameGreen = prefs.getString(KEY_NAME_GREEN, "") ?: ""
    }

    private fun saveState() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_SCORE_LEFT, scoreLeft)
            .putInt(KEY_SCORE_RIGHT, scoreRight)
            .putLong(KEY_TIME_LEFT_MILLIS, timeLeftMillis)
            .putLong(KEY_SAVED_DURATION_MILLIS, savedDurationMillis)
            .putBoolean(KEY_IS_RED_ON_LEFT, isRedOnLeft)
            .putString(KEY_ACTIVE_PRIORITY, activePriority)
            .putBoolean(KEY_CARD_LEFT_WHITE, binding.cardLeftWhite.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_LEFT_YELLOW, binding.cardLeftYellow.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_LEFT_RED, binding.cardLeftRed.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_LEFT_BLACK, binding.cardLeftBlack.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_WHITE, binding.cardRightWhite.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_YELLOW, binding.cardRightYellow.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_RED, binding.cardRightRed.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_BLACK, binding.cardRightBlack.visibility == View.VISIBLE)
            .putInt(KEY_CURRENT_PERIOD, currentPeriod)
            .putString(KEY_PERIOD_SNAPSHOTS, serializeSnapshots())
            .putString(KEY_WEAPON, currentWeapon)
            .putString(KEY_NAME_RED, nameRed)
            .putString(KEY_NAME_GREEN, nameGreen)
            .apply()
    }

    // Timer

    private fun setupTimer() {
        updateTimerText()
        binding.btnStartStop.setOnClickListener {
            if (isRunning) stopTimer() else startTimer()
        }
    }

    private fun startTimer() {
        if (timeLeftMillis <= 0) return

        isRunning = true
        binding.btnStartStop.text = getString(R.string.btn_stop)
        binding.btnStartStop.setBackgroundResource(R.drawable.bg_start_red)

        countDownTimer = object : CountDownTimer(timeLeftMillis, TICK_INTERVAL_MS) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftMillis = millisUntilFinished
                updateTimerText()
            }

            override fun onFinish() {
                timeLeftMillis = 0
                updateTimerText()
                stopTimer()
                playEndOfTimeAlert()
            }
        }.start()
    }

    private fun playEndOfTimeAlert() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_SOUND_ENABLED, true)) return

        try {
            val toneGenerator = android.media.ToneGenerator(
                android.media.AudioManager.STREAM_ALARM,
                android.media.ToneGenerator.MAX_VOLUME
            )
            toneGenerator.startTone(android.media.ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 800)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                toneGenerator.release()
            }, 900)
        } catch (_: Exception) {
            // Ignore: absence de sortie audio ne doit pas bloquer l'app
        }

        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        if (vibrator != null && vibrator.hasVibrator()) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    android.os.VibrationEffect.createOneShot(600, android.os.VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(600)
            }
        }
    }

    private fun stopTimer() {
        isRunning = false
        countDownTimer?.cancel()
        countDownTimer = null
        binding.btnStartStop.text = getString(R.string.btn_start)
        binding.btnStartStop.setBackgroundResource(R.drawable.bg_start_green)
    }

    private fun updateTimerText() {
        if (timeLeftMillis >= TEN_SECONDS_MS) {
            val totalSeconds = (timeLeftMillis / 1000).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            binding.tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        } else {
            val seconds = (timeLeftMillis / 1000).toInt()
            val centiseconds = (timeLeftMillis % 1000 / 10).toInt()
            binding.tvTimer.text = String.format(Locale.getDefault(), "%02d.%02d", seconds, centiseconds)
        }
    }

    // Scores
    private fun setupScores() {
        binding.btnAddLeft.setOnClickListener {
            scoreLeft++
            updateScores()
        }
        binding.btnRemoveLeft.setOnClickListener {
            if (scoreLeft > 0) scoreLeft--
            updateScores()
        }
        binding.btnAddRight.setOnClickListener {
            scoreRight++
            updateScores()
        }
        binding.btnRemoveRight.setOnClickListener {
            if (scoreRight > 0) scoreRight--
            updateScores()
        }

        binding.tvScoreLeft.setOnClickListener {
            scoreLeft++
            updateScores()
        }
        binding.tvScoreRight.setOnClickListener {
            scoreRight++
            updateScores()
        }
    }

    private fun updateScores() {
        binding.tvScoreLeft.text = scoreLeft.toString()
        binding.tvScoreRight.text = scoreRight.toString()
    }

    // Priority
    private fun setupPriority() {
        binding.tvPriorityLeft.setOnClickListener {
            activePriority = if (activePriority == "left") null else "left"
            updatePriorityViews()
        }
        binding.tvPriorityRight.setOnClickListener {
            activePriority = if (activePriority == "right") null else "right"
            updatePriorityViews()
        }
    }

    private fun updatePriorityViews() {
        val defaultColor = androidx.core.content.ContextCompat.getColor(this, R.color.color_text_muted)
        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        val leftActiveColor = if (isRedOnLeft) redColor else greenColor
        val rightActiveColor = if (isRedOnLeft) greenColor else redColor

        binding.tvPriorityLeft.setTextColor(if (activePriority == "left") leftActiveColor else defaultColor)
        binding.tvPriorityRight.setTextColor(if (activePriority == "right") rightActiveColor else defaultColor)
    }

    // Side switch
    private fun setupSideSwap() {
        applySideColors()
        binding.btnMenu.setOnClickListener {
            showMenuSheet()
        }
    }

    private fun swapSides() {
        isRedOnLeft = !isRedOnLeft

        val tempScore = scoreLeft
        scoreLeft = scoreRight
        scoreRight = tempScore

        activePriority = when (activePriority) {
            "left" -> "right"
            "right" -> "left"
            else -> null
        }

        swapVisibility(binding.cardLeftWhite, binding.cardRightWhite)
        swapVisibility(binding.cardLeftYellow, binding.cardRightYellow)
        swapVisibility(binding.cardLeftRed, binding.cardRightRed)
        swapVisibility(binding.cardLeftBlack, binding.cardRightBlack)

        applySideColors()
        updateScores()
        updatePriorityViews()
    }

    private fun swapVisibility(a: View, b: View) {
        val temp = a.visibility
        a.visibility = b.visibility
        b.visibility = temp
    }

    private fun applySideColors() {
        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        val redName = nameRed.ifBlank { getString(R.string.label_left) }
        val greenName = nameGreen.ifBlank { getString(R.string.label_right) }

        binding.tvLabelLeft.text = if (isRedOnLeft) redName else greenName
        binding.tvLabelRight.text = if (isRedOnLeft) greenName else redName

        binding.tvScoreLeft.setTextColor(if (isRedOnLeft) redColor else greenColor)
        binding.tvScoreRight.setTextColor(if (isRedOnLeft) greenColor else redColor)
    }

    // Cards
    private fun setupCards() {
        binding.btnWhite.setOnClickListener {
            openPourQui("#FFFFFF", binding.cardLeftWhite, binding.cardRightWhite)
        }
        binding.btnYellow.setOnClickListener {
            openYellowCardDialog()
        }
        binding.btnRed.setOnClickListener {
            openPourQui("#F44336", binding.cardLeftRed, binding.cardRightRed)
        }
        binding.btnBlack.setOnClickListener {
            openPourQui("#000000", binding.cardLeftBlack, binding.cardRightBlack)
        }

        binding.cardLeftWhite.setOnClickListener { binding.cardLeftWhite.visibility = View.INVISIBLE }
        binding.cardLeftYellow.setOnClickListener { binding.cardLeftYellow.visibility = View.INVISIBLE }
        binding.cardLeftRed.setOnClickListener { binding.cardLeftRed.visibility = View.INVISIBLE }
        binding.cardLeftBlack.setOnClickListener { binding.cardLeftBlack.visibility = View.INVISIBLE }
        binding.cardRightWhite.setOnClickListener { binding.cardRightWhite.visibility = View.INVISIBLE }
        binding.cardRightYellow.setOnClickListener { binding.cardRightYellow.visibility = View.INVISIBLE }
        binding.cardRightRed.setOnClickListener { binding.cardRightRed.visibility = View.INVISIBLE }
        binding.cardRightBlack.setOnClickListener { binding.cardRightBlack.visibility = View.INVISIBLE }
    }

    private fun openPourQui(colorHex: String, cardViewLeft: View, cardViewRight: View) {
        val dialogBinding = DialogPourQuiBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this).setView(dialogBinding.root).create()

        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        dialogBinding.btnPourLeft.text = binding.tvLabelLeft.text
        dialogBinding.btnPourRight.text = binding.tvLabelRight.text
        dialogBinding.btnPourLeft.setBackgroundColor(if (isRedOnLeft) redColor else greenColor)
        dialogBinding.btnPourRight.setBackgroundColor(if (isRedOnLeft) greenColor else redColor)

        dialogBinding.btnPourLeft.setOnClickListener {
            dialog.dismiss()
            cardViewLeft.visibility = View.VISIBLE
            openCardConfirmation(colorHex)
        }
        dialogBinding.btnPourRight.setOnClickListener {
            dialog.dismiss()
            cardViewRight.visibility = View.VISIBLE
            openCardConfirmation(colorHex)
        }

        dialog.show()
    }

    private fun openYellowCardDialog() {
        val dialogBinding = DialogPourQuiBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this).setView(dialogBinding.root).create()

        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        dialogBinding.btnPourLeft.text = binding.tvLabelLeft.text
        dialogBinding.btnPourRight.text = binding.tvLabelRight.text
        dialogBinding.btnPourLeft.setBackgroundColor(if (isRedOnLeft) redColor else greenColor)
        dialogBinding.btnPourRight.setBackgroundColor(if (isRedOnLeft) greenColor else redColor)

        dialogBinding.btnPourLeft.setOnClickListener {
            dialog.dismiss()
            if (binding.cardLeftYellow.visibility == View.VISIBLE) {
                binding.cardLeftRed.visibility = View.VISIBLE
                openCardConfirmation("#F44336")
            } else {
                binding.cardLeftYellow.visibility = View.VISIBLE
                openCardConfirmation("#FFEB3B")
            }
        }
        dialogBinding.btnPourRight.setOnClickListener {
            dialog.dismiss()
            if (binding.cardRightYellow.visibility == View.VISIBLE) {
                binding.cardRightRed.visibility = View.VISIBLE
                openCardConfirmation("#F44336")
            } else {
                binding.cardRightYellow.visibility = View.VISIBLE
                openCardConfirmation("#FFEB3B")
            }
        }

        dialog.show()
    }

    private fun openCardConfirmation(colorHex: String) {
        val intent = Intent(this, CardConfirmationActivity::class.java)
        intent.putExtra(CardConfirmationActivity.EXTRA_COLOR, colorHex)
        startActivity(intent)
    }

    // Period
    private fun updatePeriodText() {
        binding.tvPeriod.text = getString(R.string.period_format, currentPeriod)
    }

    private fun setupPeriodDialog() {
        binding.tvPeriod.setOnClickListener {
            if (isRunning) stopTimer()
            val dialogBinding = DialogPeriodBinding.inflate(layoutInflater)
            val dialog = AlertDialog.Builder(this).setView(dialogBinding.root).create()

            dialogBinding.tvPeriodDialogTitle.text = getString(R.string.period_format, currentPeriod)

            dialogBinding.btnNextPeriod.setOnClickListener {
                dialog.dismiss()
                goToNextPeriod()
            }

            if (currentPeriod >= 2) {
                dialogBinding.btnPrevPeriod.visibility = View.VISIBLE
                dialogBinding.btnPrevPeriod.setOnClickListener {
                    dialog.dismiss()
                    goToPreviousPeriod()
                }
            }

            dialog.show()
        }
    }

    private fun captureSnapshot() = PeriodSnapshot(
        scoreLeft = scoreLeft,
        scoreRight = scoreRight,
        timeLeftMillis = timeLeftMillis,
        activePriority = activePriority,
        cardLeftWhite = binding.cardLeftWhite.visibility == View.VISIBLE,
        cardLeftYellow = binding.cardLeftYellow.visibility == View.VISIBLE,
        cardLeftRed = binding.cardLeftRed.visibility == View.VISIBLE,
        cardLeftBlack = binding.cardLeftBlack.visibility == View.VISIBLE,
        cardRightWhite = binding.cardRightWhite.visibility == View.VISIBLE,
        cardRightYellow = binding.cardRightYellow.visibility == View.VISIBLE,
        cardRightRed = binding.cardRightRed.visibility == View.VISIBLE,
        cardRightBlack = binding.cardRightBlack.visibility == View.VISIBLE
    )

    private fun restoreSnapshot(snapshot: PeriodSnapshot) {
        scoreLeft = snapshot.scoreLeft
        scoreRight = snapshot.scoreRight
        timeLeftMillis = snapshot.timeLeftMillis
        activePriority = snapshot.activePriority
        binding.cardLeftWhite.visibility = if (snapshot.cardLeftWhite) View.VISIBLE else View.INVISIBLE
        binding.cardLeftYellow.visibility = if (snapshot.cardLeftYellow) View.VISIBLE else View.INVISIBLE
        binding.cardLeftRed.visibility = if (snapshot.cardLeftRed) View.VISIBLE else View.INVISIBLE
        binding.cardLeftBlack.visibility = if (snapshot.cardLeftBlack) View.VISIBLE else View.INVISIBLE
        binding.cardRightWhite.visibility = if (snapshot.cardRightWhite) View.VISIBLE else View.INVISIBLE
        binding.cardRightYellow.visibility = if (snapshot.cardRightYellow) View.VISIBLE else View.INVISIBLE
        binding.cardRightRed.visibility = if (snapshot.cardRightRed) View.VISIBLE else View.INVISIBLE
        binding.cardRightBlack.visibility = if (snapshot.cardRightBlack) View.VISIBLE else View.INVISIBLE

        updateScores()
        updatePriorityViews()
        updateTimerText()
    }

    private fun goToNextPeriod() {
        periodSnapshots[currentPeriod] = captureSnapshot()
        currentPeriod++

        val existing = periodSnapshots[currentPeriod]
        if (existing != null) {
            restoreSnapshot(existing)
        } else {
            timeLeftMillis = savedDurationMillis
            activePriority = null
            updatePriorityViews()
            updateTimerText()
        }
        updatePeriodText()
    }

    private fun goToPreviousPeriod() {
        if (currentPeriod < 2) return
        periodSnapshots[currentPeriod] = captureSnapshot()
        currentPeriod--

        periodSnapshots[currentPeriod]?.let { restoreSnapshot(it) }
        updatePeriodText()
    }

    private fun serializeSnapshots(): String {
        val array = JSONArray()
        for ((period, snapshot) in periodSnapshots) {
            val obj = JSONObject()
            obj.put("period", period)
            obj.put("scoreLeft", snapshot.scoreLeft)
            obj.put("scoreRight", snapshot.scoreRight)
            obj.put("timeLeftMillis", snapshot.timeLeftMillis)
            obj.put("activePriority", snapshot.activePriority ?: JSONObject.NULL)
            obj.put("cardLeftWhite", snapshot.cardLeftWhite)
            obj.put("cardLeftYellow", snapshot.cardLeftYellow)
            obj.put("cardLeftRed", snapshot.cardLeftRed)
            obj.put("cardLeftBlack", snapshot.cardLeftBlack)
            obj.put("cardRightWhite", snapshot.cardRightWhite)
            obj.put("cardRightYellow", snapshot.cardRightYellow)
            obj.put("cardRightRed", snapshot.cardRightRed)
            obj.put("cardRightBlack", snapshot.cardRightBlack)
            array.put(obj)
        }
        return array.toString()
    }

    private fun deserializeSnapshots(json: String) {
        periodSnapshots.clear()
        if (json.isEmpty()) return
        val array = JSONArray(json)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            periodSnapshots[obj.getInt("period")] = PeriodSnapshot(
                scoreLeft = obj.getInt("scoreLeft"),
                scoreRight = obj.getInt("scoreRight"),
                timeLeftMillis = obj.getLong("timeLeftMillis"),
                activePriority = if (obj.isNull("activePriority")) null else obj.getString("activePriority"),
                cardLeftWhite = obj.getBoolean("cardLeftWhite"),
                cardLeftYellow = obj.getBoolean("cardLeftYellow"),
                cardLeftRed = obj.getBoolean("cardLeftRed"),
                cardLeftBlack = obj.getBoolean("cardLeftBlack"),
                cardRightWhite = obj.getBoolean("cardRightWhite"),
                cardRightYellow = obj.getBoolean("cardRightYellow"),
                cardRightRed = obj.getBoolean("cardRightRed"),
                cardRightBlack = obj.getBoolean("cardRightBlack")
            )
        }
    }

    // Weapon

    private fun setupDoubleTouch() {
        binding.btnDoubleTouch.setOnClickListener {
            scoreLeft++
            scoreRight++
            updateScores()
        }
    }

    private fun applyWeaponRules() {
        val isEpee = currentWeapon == "epee"
        binding.btnDoubleTouch.visibility = if (isEpee) View.VISIBLE else View.INVISIBLE
    }

    private fun setupHeaderNotImplemented() {
        binding.btnNotImplemented.setOnClickListener {
            Toast.makeText(this, "Not implemented yet", Toast.LENGTH_SHORT).show()
        }
    }

    // Menu
    private fun showMenuSheet() {
        if (isRunning) stopTimer()

        val sheetBinding = BottomSheetMenuBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(sheetBinding.root)

        fun refreshDigits() {
            val totalSeconds = (timeLeftMillis / 1000).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            sheetBinding.tvMinTens.text = (minutes / 10).toString()
            sheetBinding.tvMinUnits.text = (minutes % 10).toString()
            sheetBinding.tvSecTens.text = (seconds / 10).toString()
            sheetBinding.tvSecUnits.text = (seconds % 10).toString()
        }

        fun setFromDigits(mt: Int, mu: Int, st: Int, su: Int) {
            val newMinutes = mt * 10 + mu
            val newSeconds = st * 10 + su
            val newMillis = (newMinutes * 60L + newSeconds) * 1000L
            timeLeftMillis = newMillis
            savedDurationMillis = newMillis
            refreshDigits()
            updateTimerText()
        }

        fun getDigits(): IntArray {
            val totalSeconds = (timeLeftMillis / 1000).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            val mt = minutes / 10
            val mu = minutes % 10
            val st = seconds / 10
            val su = seconds % 10
            return intArrayOf(mt, mu, st, su)
        }

        fun plusMinTens() {
            val (mt0, mu, st, su) = getDigits()
            var mt = mt0

            if (mt == 5) return

            mt += 1
            setFromDigits(mt, mu, st, su)
        }

        fun minusMinTens() {
            val (mt0, mu, st, su) = getDigits()
            var mt = mt0
            if (mt == 0) return
            mt -= 1
            setFromDigits(mt, mu, st, su)
        }

        fun plusMinUnits() {
            val (mt0, mu0, st, su) = getDigits()
            var mt = mt0
            var mu = mu0

            if (mt == 5 && mu == 9) return

            mu += 1
            if (mu == 10) {
                mu = 0
                mt += 1
            }

            setFromDigits(mt, mu, st, su)
        }

        fun minusMinUnits() {
            val (mt0, mu0, st, su) = getDigits()
            var mt = mt0
            var mu = mu0

            if (mt == 0 && mu == 0) return

            mu -= 1
            if (mu < 0) {
                mu = 9
                mt -= 1
            }

            setFromDigits(mt, mu, st, su)
        }

        fun plusSecTens() {
            val (mt0, mu0, st0, su) = getDigits()
            var mt = mt0
            var mu = mu0
            var st = st0

            if (mt == 5 && mu == 9 && st == 5) return

            if (st < 5) {
                st += 1
            } else {
                st = 0
                mu += 1
                if (mu == 10) {
                    mu = 0
                    mt += 1
                }
            }

            setFromDigits(mt, mu, st, su)
        }

        fun minusSecTens() {
            val (mt0, mu0, st0, su) = getDigits()
            var mt = mt0
            var mu = mu0
            var st = st0

            if (mt == 0 && mu == 0 && st == 0) return

            if (st > 0) {
                st -= 1
            } else {
                if (mt == 0 && mu == 0) return
                st = 5
                mu -= 1
                if (mu < 0) {
                    mu = 9
                    mt -= 1
                }
            }

            setFromDigits(mt, mu, st, su)
        }

        fun plusSecUnits() {
            val (mt0, mu0, st0, su0) = getDigits()
            var mt = mt0
            var mu = mu0
            var st = st0
            var su = su0

            if (mt == 5 && mu == 9 && st == 5 && su == 9) return

            su += 1
            if (su == 10) {
                su = 0
                st += 1
                if (st == 6) {
                    st = 0
                    mu += 1
                    if (mu == 10) {
                        mu = 0
                        mt += 1
                    }
                }
            }

            setFromDigits(mt, mu, st, su)
        }

        fun minusSecUnits() {
            val (mt0, mu0, st0, su0) = getDigits()
            var mt = mt0
            var mu = mu0
            var st = st0
            var su = su0

            if (mt == 0 && mu == 0 && st == 0 && su == 0) return

            su -= 1
            if (su < 0) {
                su = 9
                st -= 1
                if (st < 0) {
                    st = 5
                    mu -= 1
                    if (mu < 0) {
                        mu = 9
                        mt -= 1
                    }
                }
            }

            setFromDigits(mt, mu, st, su)
        }

        fun applyPreset(millis: Long) {
            timeLeftMillis = millis
            savedDurationMillis = millis
            refreshDigits()
            updateTimerText()
            dialog.dismiss()
        }

        refreshDigits()

        sheetBinding.btnMinTensUp.setOnClickListener { plusMinTens() }
        sheetBinding.btnMinTensDown.setOnClickListener { minusMinTens() }
        sheetBinding.btnMinUnitsUp.setOnClickListener { plusMinUnits() }
        sheetBinding.btnMinUnitsDown.setOnClickListener { minusMinUnits() }
        sheetBinding.btnSecTensUp.setOnClickListener { plusSecTens() }
        sheetBinding.btnSecTensDown.setOnClickListener { minusSecTens() }
        sheetBinding.btnSecUnitsUp.setOnClickListener { plusSecUnits() }
        sheetBinding.btnSecUnitsDown.setOnClickListener { minusSecUnits() }

        sheetBinding.btnPreset1.setOnClickListener { applyPreset(60_000) }
        sheetBinding.btnPreset2.setOnClickListener { applyPreset(120_000) }
        sheetBinding.btnPreset3.setOnClickListener { applyPreset(180_000) }

        sheetBinding.btnResetScore.setOnClickListener {
            scoreLeft = 0
            scoreRight = 0
            updateScores()
            dialog.dismiss()
        }

        sheetBinding.btnResetAll.setOnClickListener {
            scoreLeft = 0
            scoreRight = 0
            timeLeftMillis = savedDurationMillis
            activePriority = null
            binding.cardLeftWhite.visibility = View.INVISIBLE
            binding.cardLeftYellow.visibility = View.INVISIBLE
            binding.cardLeftRed.visibility = View.INVISIBLE
            binding.cardLeftBlack.visibility = View.INVISIBLE
            binding.cardRightWhite.visibility = View.INVISIBLE
            binding.cardRightYellow.visibility = View.INVISIBLE
            binding.cardRightRed.visibility = View.INVISIBLE
            binding.cardRightBlack.visibility = View.INVISIBLE
            periodSnapshots.clear()
            currentPeriod = 1
            updateScores()
            updatePriorityViews()
            updatePeriodText()
            refreshDigits()
            updateTimerText()
            dialog.dismiss()
        }

        sheetBinding.btnSwapSidesSheet.setOnClickListener {
            swapSides()
            dialog.dismiss()
        }

        sheetBinding.btnSettingsSheet.setOnClickListener {
            dialog.dismiss()
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        dialog.setOnShowListener {
            val bottomSheet = dialog.findViewById<android.widget.FrameLayout>(
                com.google.android.material.R.id.design_bottom_sheet
            )
            bottomSheet?.let {
                val behavior = com.google.android.material.bottomsheet.BottomSheetBehavior.from(it)
                behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
                behavior.skipCollapsed = true
            }
        }
        dialog.show()
    }
}