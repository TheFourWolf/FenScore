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

package fr.thirdwolf.escrime_score

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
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

    // Views
    private lateinit var tvTimer: TextView
    private lateinit var tvPeriod: TextView
    private lateinit var btnStartStop: AppCompatButton
    private lateinit var btnMenu: TextView
    private lateinit var btnNotImplemented: TextView
    private lateinit var tvLabelLeft: TextView
    private lateinit var tvLabelRight: TextView
    private lateinit var tvScoreLeft: TextView
    private lateinit var tvScoreRight: TextView
    private lateinit var tvPriorityLeft: TextView
    private lateinit var tvPriorityRight: TextView
    private lateinit var btnDoubleTouch: AppCompatButton

    private lateinit var cardLeftWhite: View
    private lateinit var cardLeftYellow: View
    private lateinit var cardLeftRed: View
    private lateinit var cardLeftBlack: View
    private lateinit var cardRightWhite: View
    private lateinit var cardRightYellow: View
    private lateinit var cardRightRed: View
    private lateinit var cardRightBlack: View

    // Side
    private var isRedOnLeft = true

    /// Period
    private var currentPeriod = 1
    private val periodSnapshots = mutableMapOf<Int, PeriodSnapshot>()

    private var currentWeapon = "foil"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        bindViews()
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
        setupWeaponDialog()
        applyWeaponRules()
    }

    override fun onPause() {
        super.onPause()
        saveState()
    }

    private fun bindViews() {
        tvTimer = findViewById(R.id.tvTimer)
        tvPeriod = findViewById(R.id.tvPeriod)
        btnStartStop = findViewById(R.id.btnStartStop)
        btnMenu = findViewById(R.id.btnMenu)
        btnNotImplemented = findViewById(R.id.btn_not_implemented)
        tvLabelLeft = findViewById(R.id.tvLabelLeft)
        tvLabelRight = findViewById(R.id.tvLabelRight)
        tvScoreLeft = findViewById(R.id.tvScoreLeft)
        tvScoreRight = findViewById(R.id.tvScoreRight)
        tvPriorityLeft = findViewById(R.id.tvPriorityLeft)
        tvPriorityRight = findViewById(R.id.tvPriorityRight)
        btnDoubleTouch = findViewById(R.id.btnDoubleTouch)
        cardLeftWhite = findViewById(R.id.cardLeftWhite)
        cardLeftYellow = findViewById(R.id.cardLeftYellow)
        cardLeftRed = findViewById(R.id.cardLeftRed)
        cardLeftBlack = findViewById(R.id.cardLeftBlack)
        cardRightWhite = findViewById(R.id.cardRightWhite)
        cardRightYellow = findViewById(R.id.cardRightYellow)
        cardRightRed = findViewById(R.id.cardRightRed)
        cardRightBlack = findViewById(R.id.cardRightBlack)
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

        cardLeftWhite.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_WHITE, false)) View.VISIBLE else View.INVISIBLE
        cardLeftYellow.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_YELLOW, false)) View.VISIBLE else View.INVISIBLE
        cardLeftRed.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_RED, false)) View.VISIBLE else View.INVISIBLE
        cardLeftBlack.visibility = if (prefs.getBoolean(KEY_CARD_LEFT_BLACK, false)) View.VISIBLE else View.INVISIBLE
        cardRightWhite.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_WHITE, false)) View.VISIBLE else View.INVISIBLE
        cardRightYellow.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_YELLOW, false)) View.VISIBLE else View.INVISIBLE
        cardRightRed.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_RED, false)) View.VISIBLE else View.INVISIBLE
        cardRightBlack.visibility = if (prefs.getBoolean(KEY_CARD_RIGHT_BLACK, false)) View.VISIBLE else View.INVISIBLE

        currentPeriod = prefs.getInt(KEY_CURRENT_PERIOD, 1)
        deserializeSnapshots(prefs.getString(KEY_PERIOD_SNAPSHOTS, "") ?: "")
        currentWeapon = prefs.getString(KEY_WEAPON, currentWeapon) ?: currentWeapon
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
            .putBoolean(KEY_CARD_LEFT_WHITE, cardLeftWhite.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_LEFT_YELLOW, cardLeftYellow.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_LEFT_RED, cardLeftRed.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_LEFT_BLACK, cardLeftBlack.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_WHITE, cardRightWhite.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_YELLOW, cardRightYellow.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_RED, cardRightRed.visibility == View.VISIBLE)
            .putBoolean(KEY_CARD_RIGHT_BLACK, cardRightBlack.visibility == View.VISIBLE)
            .putInt(KEY_CURRENT_PERIOD, currentPeriod)
            .putString(KEY_PERIOD_SNAPSHOTS, serializeSnapshots())
            .putString(KEY_WEAPON, currentWeapon)
            .apply()
    }

    // Timer

    private fun setupTimer() {
        updateTimerText()
        btnStartStop.setOnClickListener {
            if (isRunning) stopTimer() else startTimer()
        }
    }

    private fun startTimer() {
        if (timeLeftMillis <= 0) return

        isRunning = true
        btnStartStop.text = getString(R.string.btn_stop)
        btnStartStop.setBackgroundResource(R.drawable.bg_start_red)

        countDownTimer = object : CountDownTimer(timeLeftMillis, TICK_INTERVAL_MS) {
            override fun onTick(millisUntilFinished: Long) {
                timeLeftMillis = millisUntilFinished
                updateTimerText()
            }

            override fun onFinish() {
                timeLeftMillis = 0
                updateTimerText()
                stopTimer()
            }
        }.start()
    }

    private fun stopTimer() {
        isRunning = false
        countDownTimer?.cancel()
        countDownTimer = null
        btnStartStop.text = getString(R.string.btn_start)
        btnStartStop.setBackgroundResource(R.drawable.bg_start_green)
    }

    private fun updateTimerText() {
        if (timeLeftMillis >= TEN_SECONDS_MS) {
            val totalSeconds = (timeLeftMillis / 1000).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        } else {
            val seconds = (timeLeftMillis / 1000).toInt()
            val centiseconds = (timeLeftMillis % 1000 / 10).toInt()
            tvTimer.text = String.format(Locale.getDefault(), "%02d.%02d", seconds, centiseconds)
        }
    }

    // Scores

    private fun setupScores() {
        findViewById<AppCompatButton>(R.id.btnAddLeft).setOnClickListener {
            scoreLeft++
            updateScores()
        }
        findViewById<AppCompatButton>(R.id.btnRemoveLeft).setOnClickListener {
            if (scoreLeft > 0) scoreLeft--
            updateScores()
        }
        findViewById<AppCompatButton>(R.id.btnAddRight).setOnClickListener {
            scoreRight++
            updateScores()
        }
        findViewById<AppCompatButton>(R.id.btnRemoveRight).setOnClickListener {
            if (scoreRight > 0) scoreRight--
            updateScores()
        }

        tvScoreLeft.setOnClickListener {
            scoreLeft++
            updateScores()
        }
        tvScoreRight.setOnClickListener {
            scoreRight++
            updateScores()
        }
    }

    private fun updateScores() {
        tvScoreLeft.text = scoreLeft.toString()
        tvScoreRight.text = scoreRight.toString()
    }

    // Priority

    private fun setupPriority() {
        tvPriorityLeft.setOnClickListener {
            activePriority = if (activePriority == "left") null else "left"
            updatePriorityViews()
        }
        tvPriorityRight.setOnClickListener {
            activePriority = if (activePriority == "right") null else "right"
            updatePriorityViews()
        }
    }

    private fun updatePriorityViews() {
        val defaultColor = "#616161".toColorInt()
        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        val leftActiveColor = if (isRedOnLeft) redColor else greenColor
        val rightActiveColor = if (isRedOnLeft) greenColor else redColor

        tvPriorityLeft.setTextColor(if (activePriority == "left") leftActiveColor else defaultColor)
        tvPriorityRight.setTextColor(if (activePriority == "right") rightActiveColor else defaultColor)
    }

    // Side Swap

    private fun setupSideSwap() {
        applySideColors()
        btnMenu.setOnClickListener {
            showMenuSheet()
        }
    }

    private fun swapSides() {
        isRedOnLeft = !isRedOnLeft

        val tempScore = scoreLeft
        scoreLeft = scoreRight
        scoreRight = tempScore

        swapVisibility(cardLeftWhite, cardRightWhite)
        swapVisibility(cardLeftYellow, cardRightYellow)
        swapVisibility(cardLeftRed, cardRightRed)
        swapVisibility(cardLeftBlack, cardRightBlack)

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

        tvLabelLeft.text = getString(if (isRedOnLeft) R.string.label_left else R.string.label_right)
        tvLabelRight.text = getString(if (isRedOnLeft) R.string.label_right else R.string.label_left)

        tvScoreLeft.setTextColor(if (isRedOnLeft) redColor else greenColor)
        tvScoreRight.setTextColor(if (isRedOnLeft) greenColor else redColor)
    }

    // Cards

    private fun setupCards() {
        findViewById<AppCompatButton>(R.id.btnWhite).setOnClickListener {
            openPourQui("#FFFFFF", cardLeftWhite, cardRightWhite)
        }
        findViewById<AppCompatButton>(R.id.btnYellow).setOnClickListener {
            openYellowCardDialog()
        }
        findViewById<AppCompatButton>(R.id.btnRed).setOnClickListener {
            openPourQui("#F44336", cardLeftRed, cardRightRed)
        }
        findViewById<AppCompatButton>(R.id.btnBlack).setOnClickListener {
            openPourQui("#000000", cardLeftBlack, cardRightBlack)
        }

        cardLeftWhite.setOnClickListener { cardLeftWhite.visibility = View.INVISIBLE }
        cardLeftYellow.setOnClickListener { cardLeftYellow.visibility = View.INVISIBLE }
        cardLeftRed.setOnClickListener { cardLeftRed.visibility = View.INVISIBLE }
        cardLeftBlack.setOnClickListener { cardLeftBlack.visibility = View.INVISIBLE }
        cardRightWhite.setOnClickListener { cardRightWhite.visibility = View.INVISIBLE }
        cardRightYellow.setOnClickListener { cardRightYellow.visibility = View.INVISIBLE }
        cardRightRed.setOnClickListener { cardRightRed.visibility = View.INVISIBLE }
        cardRightBlack.setOnClickListener { cardRightBlack.visibility = View.INVISIBLE }
    }

    private fun openPourQui(colorHex: String, cardViewLeft: View, cardViewRight: View) {
        val view = layoutInflater.inflate(R.layout.dialog_pour_qui, null)
        val dialog = AlertDialog.Builder(this).setView(view).create()

        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        val btnLeft = view.findViewById<AppCompatButton>(R.id.btnPourLeft)
        val btnRight = view.findViewById<AppCompatButton>(R.id.btnPourRight)

        btnLeft.text = tvLabelLeft.text
        btnRight.text = tvLabelRight.text
        btnLeft.setBackgroundColor(if (isRedOnLeft) redColor else greenColor)
        btnRight.setBackgroundColor(if (isRedOnLeft) greenColor else redColor)

        btnLeft.setOnClickListener {
            dialog.dismiss()
            cardViewLeft.visibility = View.VISIBLE
            openCardConfirmation(colorHex)
        }
        btnRight.setOnClickListener {
            dialog.dismiss()
            cardViewRight.visibility = View.VISIBLE
            openCardConfirmation(colorHex)
        }

        dialog.show()
    }

    private fun openYellowCardDialog() {
        val view = layoutInflater.inflate(R.layout.dialog_pour_qui, null)
        val dialog = AlertDialog.Builder(this).setView(view).create()

        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        val btnLeft = view.findViewById<AppCompatButton>(R.id.btnPourLeft)
        val btnRight = view.findViewById<AppCompatButton>(R.id.btnPourRight)

        btnLeft.text = tvLabelLeft.text
        btnRight.text = tvLabelRight.text
        btnLeft.setBackgroundColor(if (isRedOnLeft) redColor else greenColor)
        btnRight.setBackgroundColor(if (isRedOnLeft) greenColor else redColor)

        btnLeft.setOnClickListener {
            dialog.dismiss()
            if (cardLeftYellow.visibility == View.VISIBLE) {
                cardLeftRed.visibility = View.VISIBLE
                openCardConfirmation("#F44336")
            } else {
                cardLeftYellow.visibility = View.VISIBLE
                openCardConfirmation("#FFEB3B")
            }
        }
        btnRight.setOnClickListener {
            dialog.dismiss()
            if (cardRightYellow.visibility == View.VISIBLE) {
                cardRightRed.visibility = View.VISIBLE
                openCardConfirmation("#F44336")
            } else {
                cardRightYellow.visibility = View.VISIBLE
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
        tvPeriod.text = getString(R.string.period_format, currentPeriod)
    }

    private fun setupPeriodDialog() {
        tvPeriod.setOnClickListener {
            val view = layoutInflater.inflate(R.layout.dialog_period, null)
            val dialog = AlertDialog.Builder(this).setView(view).create()

            view.findViewById<TextView>(R.id.tvPeriodDialogTitle).text =
                getString(R.string.period_format, currentPeriod)

            view.findViewById<AppCompatButton>(R.id.btnNextPeriod).setOnClickListener {
                dialog.dismiss()
                goToNextPeriod()
            }

            val btnPrev = view.findViewById<AppCompatButton>(R.id.btnPrevPeriod)
            if (currentPeriod >= 2) {
                btnPrev.visibility = View.VISIBLE
                btnPrev.setOnClickListener {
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
        cardLeftWhite = cardLeftWhite.visibility == View.VISIBLE,
        cardLeftYellow = cardLeftYellow.visibility == View.VISIBLE,
        cardLeftRed = cardLeftRed.visibility == View.VISIBLE,
        cardLeftBlack = cardLeftBlack.visibility == View.VISIBLE,
        cardRightWhite = cardRightWhite.visibility == View.VISIBLE,
        cardRightYellow = cardRightYellow.visibility == View.VISIBLE,
        cardRightRed = cardRightRed.visibility == View.VISIBLE,
        cardRightBlack = cardRightBlack.visibility == View.VISIBLE
    )

    private fun restoreSnapshot(snapshot: PeriodSnapshot) {
        scoreLeft = snapshot.scoreLeft
        scoreRight = snapshot.scoreRight
        timeLeftMillis = snapshot.timeLeftMillis
        activePriority = snapshot.activePriority
        cardLeftWhite.visibility = if (snapshot.cardLeftWhite) View.VISIBLE else View.INVISIBLE
        cardLeftYellow.visibility = if (snapshot.cardLeftYellow) View.VISIBLE else View.INVISIBLE
        cardLeftRed.visibility = if (snapshot.cardLeftRed) View.VISIBLE else View.INVISIBLE
        cardLeftBlack.visibility = if (snapshot.cardLeftBlack) View.VISIBLE else View.INVISIBLE
        cardRightWhite.visibility = if (snapshot.cardRightWhite) View.VISIBLE else View.INVISIBLE
        cardRightYellow.visibility = if (snapshot.cardRightYellow) View.VISIBLE else View.INVISIBLE
        cardRightRed.visibility = if (snapshot.cardRightRed) View.VISIBLE else View.INVISIBLE
        cardRightBlack.visibility = if (snapshot.cardRightBlack) View.VISIBLE else View.INVISIBLE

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

    // Not implemented

    private fun setupWeaponDialog() {
        btnDoubleTouch.setOnClickListener {
            scoreLeft++
            scoreRight++
            updateScores()
        }

        btnNotImplemented.setOnClickListener {
            Toast.makeText(this, "Not implemented yet", Toast.LENGTH_SHORT).show()
        }
    }

    // Weapon
    private fun applyWeaponRules() {
        val isEpee = currentWeapon == "epee"

        btnDoubleTouch.visibility = if (isEpee) View.VISIBLE else View.INVISIBLE

        if (isEpee) {
            activePriority = null
            updatePriorityViews()
        }
    }

    // Menu
    private fun showMenuSheet() {
        if (isRunning) stopTimer()

        val view = layoutInflater.inflate(R.layout.bottom_sheet_menu, null)
        val dialog = BottomSheetDialog(this)
        dialog.setContentView(view)

        val tvMinTens = view.findViewById<TextView>(R.id.tvMinTens)
        val tvMinUnits = view.findViewById<TextView>(R.id.tvMinUnits)
        val tvSecTens = view.findViewById<TextView>(R.id.tvSecTens)
        val tvSecUnits = view.findViewById<TextView>(R.id.tvSecUnits)

        fun refreshDigits() {
            val totalSeconds = (timeLeftMillis / 1000).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            tvMinTens.text = (minutes / 10).toString()
            tvMinUnits.text = (minutes % 10).toString()
            tvSecTens.text = (seconds / 10).toString()
            tvSecUnits.text = (seconds % 10).toString()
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
                if (mt == 5 && mu == 9) return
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
                    if (mt == 5 && mu == 9) return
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

        view.findViewById<AppCompatButton>(R.id.btnMinTensUp).setOnClickListener { plusMinTens() }
        view.findViewById<AppCompatButton>(R.id.btnMinTensDown).setOnClickListener { minusMinTens() }

        view.findViewById<AppCompatButton>(R.id.btnMinUnitsUp).setOnClickListener { plusMinUnits() }
        view.findViewById<AppCompatButton>(R.id.btnMinUnitsDown).setOnClickListener { minusMinUnits() }

        view.findViewById<AppCompatButton>(R.id.btnSecTensUp).setOnClickListener { plusSecTens() }
        view.findViewById<AppCompatButton>(R.id.btnSecTensDown).setOnClickListener { minusSecTens() }

        view.findViewById<AppCompatButton>(R.id.btnSecUnitsUp).setOnClickListener { plusSecUnits() }
        view.findViewById<AppCompatButton>(R.id.btnSecUnitsDown).setOnClickListener { minusSecUnits() }

        view.findViewById<AppCompatButton>(R.id.btnPreset1).setOnClickListener { applyPreset(60_000) }
        view.findViewById<AppCompatButton>(R.id.btnPreset2).setOnClickListener { applyPreset(120_000) }
        view.findViewById<AppCompatButton>(R.id.btnPreset3).setOnClickListener { applyPreset(180_000) }

        view.findViewById<AppCompatButton>(R.id.btnResetScore).setOnClickListener {
            scoreLeft = 0
            scoreRight = 0
            updateScores()
            dialog.dismiss()
        }

        view.findViewById<AppCompatButton>(R.id.btnResetAll).setOnClickListener {
            scoreLeft = 0
            scoreRight = 0
            timeLeftMillis = savedDurationMillis
            activePriority = null
            cardLeftWhite.visibility = View.INVISIBLE
            cardLeftYellow.visibility = View.INVISIBLE
            cardLeftRed.visibility = View.INVISIBLE
            cardLeftBlack.visibility = View.INVISIBLE
            cardRightWhite.visibility = View.INVISIBLE
            cardRightYellow.visibility = View.INVISIBLE
            cardRightRed.visibility = View.INVISIBLE
            cardRightBlack.visibility = View.INVISIBLE
            periodSnapshots.clear()
            currentPeriod = 1
            updateScores()
            updatePriorityViews()
            updatePeriodText()
            refreshDigits()
            updateTimerText()
            dialog.dismiss()
        }

        view.findViewById<AppCompatButton>(R.id.btnSwapSidesSheet).setOnClickListener {
            swapSides()
            dialog.dismiss()
        }

        view.findViewById<AppCompatButton>(R.id.btnWeaponSheet).setOnClickListener {
            dialog.dismiss()

            val weaponView = layoutInflater.inflate(R.layout.dialog_weapon, null)
            val weaponDialog = AlertDialog.Builder(this).setView(weaponView).create()

            weaponView.findViewById<AppCompatButton>(R.id.btnWeaponFoil).setOnClickListener {
                currentWeapon = "foil"
                applyWeaponRules()
                weaponDialog.dismiss()
            }
            weaponView.findViewById<AppCompatButton>(R.id.btnWeaponEpee).setOnClickListener {
                currentWeapon = "epee"
                applyWeaponRules()
                weaponDialog.dismiss()
            }
            weaponView.findViewById<AppCompatButton>(R.id.btnWeaponSabre).setOnClickListener {
                currentWeapon = "sabre"
                applyWeaponRules()
                weaponDialog.dismiss()
            }

            weaponDialog.show()
        }

        dialog.show()
    }
}