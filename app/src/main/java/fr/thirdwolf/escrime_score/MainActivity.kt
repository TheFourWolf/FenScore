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

import android.os.Bundle
import android.os.CountDownTimer
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // Timer
    private var timeLeftMillis = 0L
    private var countDownTimer: CountDownTimer? = null
    private var isRunning = false

    // Scores
    private var scoreLeft = 0
    private var scoreRight = 0

    // Vues
    private lateinit var tvTimer: TextView
    private lateinit var btnStartStop: AppCompatButton
    private lateinit var tvScoreLeft: TextView
    private lateinit var tvScoreRight: TextView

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
        setupTimer()
        setupScores()
    }

    private fun bindViews() {
        tvTimer = findViewById(R.id.tvTimer)
        btnStartStop = findViewById(R.id.btnStartStop)
        tvScoreLeft = findViewById(R.id.tvScoreLeft)
        tvScoreRight = findViewById(R.id.tvScoreRight)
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

        countDownTimer = object : CountDownTimer(timeLeftMillis, 1000) {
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
        val totalSeconds = (timeLeftMillis / 1000).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        tvTimer.text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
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

        // Cliquer directement sur le score l'incrémente aussi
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
}