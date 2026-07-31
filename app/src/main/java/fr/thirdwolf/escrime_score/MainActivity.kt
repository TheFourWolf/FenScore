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
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    companion object {
        private const val TICK_INTERVAL_MS = 30L
        private const val TEN_SECONDS_MS = 10_000L

        private const val PREFS_NAME = "escrime_score_state"
        private const val KEY_SCORE_LEFT = "scoreLeft"
        private const val KEY_SCORE_RIGHT = "scoreRight"
        private const val KEY_TIME_LEFT_MILLIS = "timeLeftMillis"
        private const val KEY_IS_RED_ON_LEFT = "isRedOnLeft"
        private const val KEY_ACTIVE_PRIORITY = "activePriority"
    }

    // Timer
    private var timeLeftMillis = 3 * 60 * 1000L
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
    }

    // Sauvegarde / restauration

    private fun loadState() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        scoreLeft = prefs.getInt(KEY_SCORE_LEFT, scoreLeft)
        scoreRight = prefs.getInt(KEY_SCORE_RIGHT, scoreRight)
        timeLeftMillis = prefs.getLong(KEY_TIME_LEFT_MILLIS, timeLeftMillis)
        isRedOnLeft = prefs.getBoolean(KEY_IS_RED_ON_LEFT, isRedOnLeft)
        activePriority = prefs.getString(KEY_ACTIVE_PRIORITY, null)
        isRunning = false
    }

    private fun saveState() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putInt(KEY_SCORE_LEFT, scoreLeft)
            .putInt(KEY_SCORE_RIGHT, scoreRight)
            .putLong(KEY_TIME_LEFT_MILLIS, timeLeftMillis)
            .putBoolean(KEY_IS_RED_ON_LEFT, isRedOnLeft)
            .putString(KEY_ACTIVE_PRIORITY, activePriority)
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
        // TODO : move to the menu presets (⋮) when it will be done
        btnMenu.setOnClickListener {
            swapSides()
        }
    }

    private fun swapSides() {
        isRedOnLeft = !isRedOnLeft

        val tempScore = scoreLeft
        scoreLeft = scoreRight
        scoreRight = tempScore

        applySideColors()
        updateScores()
        updatePriorityViews()
    }

    private fun applySideColors() {
        val redColor = "#FF3B30".toColorInt()
        val greenColor = "#1B8A3D".toColorInt()

        tvLabelLeft.text = getString(if (isRedOnLeft) R.string.label_left else R.string.label_right)
        tvLabelRight.text = getString(if (isRedOnLeft) R.string.label_right else R.string.label_left)

        tvScoreLeft.setTextColor(if (isRedOnLeft) redColor else greenColor)
        tvScoreRight.setTextColor(if (isRedOnLeft) greenColor else redColor)
    }
}