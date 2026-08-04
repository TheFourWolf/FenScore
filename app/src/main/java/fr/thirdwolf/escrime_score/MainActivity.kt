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
    }

    // Timer
    private var timeLeftMillis = DEFAULT_TIME_MILLIS
    private var savedDurationMillis = DEFAULT_TIME_MILLIS
    private var countDownTimer: CountDownTimer? = null
    private var isRunning = false

    // Scores
    private var scoreLeft = 0
    private var scoreRight = 0

    // Priorité
    private var activePriority: String? = null

    // Vues
    private lateinit var tvTimer: TextView
    private lateinit var btnStartStop: AppCompatButton
    private lateinit var btnMenu: TextView
    private lateinit var tvLabelLeft: TextView
    private lateinit var tvLabelRight: TextView
    private lateinit var tvScoreLeft: TextView
    private lateinit var tvScoreRight: TextView
    private lateinit var tvPriorityLeft: TextView
    private lateinit var tvPriorityRight: TextView

    private lateinit var cardLeftWhite: View
    private lateinit var cardLeftYellow: View
    private lateinit var cardLeftRed: View
    private lateinit var cardLeftBlack: View
    private lateinit var cardRightWhite: View
    private lateinit var cardRightYellow: View
    private lateinit var cardRightRed: View
    private lateinit var cardRightBlack: View

    // Camp
    private var isRedOnLeft = true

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
    }

    override fun onPause() {
        super.onPause()
        saveState()
    }

    private fun bindViews() {
        tvTimer = findViewById(R.id.tvTimer)
        btnStartStop = findViewById(R.id.btnStartStop)
        btnMenu = findViewById(R.id.btnMenu)
        tvLabelLeft = findViewById(R.id.tvLabelLeft)
        tvLabelRight = findViewById(R.id.tvLabelRight)
        tvScoreLeft = findViewById(R.id.tvScoreLeft)
        tvScoreRight = findViewById(R.id.tvScoreRight)
        tvPriorityLeft = findViewById(R.id.tvPriorityLeft)
        tvPriorityRight = findViewById(R.id.tvPriorityRight)
        cardLeftWhite = findViewById(R.id.cardLeftWhite)
        cardLeftYellow = findViewById(R.id.cardLeftYellow)
        cardLeftRed = findViewById(R.id.cardLeftRed)
        cardLeftBlack = findViewById(R.id.cardLeftBlack)
        cardRightWhite = findViewById(R.id.cardRightWhite)
        cardRightYellow = findViewById(R.id.cardRightYellow)
        cardRightRed = findViewById(R.id.cardRightRed)
        cardRightBlack = findViewById(R.id.cardRightBlack)
    }

    // Sauvegarde / restauration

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

    // Priorité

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

    // Changement de camp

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

    // Cartons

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

    // 2e yellow card = red card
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

        fun adjustTime(deltaMillis: Long) {
            timeLeftMillis = (timeLeftMillis + deltaMillis).coerceAtLeast(0)
            savedDurationMillis = timeLeftMillis
            refreshDigits()
            updateTimerText()
        }

        fun applyPreset(millis: Long) {
            timeLeftMillis = millis
            savedDurationMillis = millis
            refreshDigits()
            updateTimerText()
            dialog.dismiss()
        }

        refreshDigits()

        view.findViewById<AppCompatButton>(R.id.btnMinTensUp).setOnClickListener { adjustTime(600_000) }
        view.findViewById<AppCompatButton>(R.id.btnMinTensDown).setOnClickListener { adjustTime(-600_000) }
        view.findViewById<AppCompatButton>(R.id.btnMinUnitsUp).setOnClickListener { adjustTime(60_000) }
        view.findViewById<AppCompatButton>(R.id.btnMinUnitsDown).setOnClickListener { adjustTime(-60_000) }
        view.findViewById<AppCompatButton>(R.id.btnSecTensUp).setOnClickListener { adjustTime(10_000) }
        view.findViewById<AppCompatButton>(R.id.btnSecTensDown).setOnClickListener { adjustTime(-10_000) }
        view.findViewById<AppCompatButton>(R.id.btnSecUnitsUp).setOnClickListener { adjustTime(1_000) }
        view.findViewById<AppCompatButton>(R.id.btnSecUnitsDown).setOnClickListener { adjustTime(-1_000) }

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
            updateScores()
            updatePriorityViews()
            refreshDigits()
            updateTimerText()
            dialog.dismiss()
        }

        view.findViewById<AppCompatButton>(R.id.btnSwapSidesSheet).setOnClickListener {
            swapSides()
            dialog.dismiss()
        }

        view.findViewById<AppCompatButton>(R.id.btnNotImplemented).setOnClickListener {
            Toast.makeText(this, "Not implemented yet", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }
}