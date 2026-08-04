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
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.toColorInt

class CardConfirmationActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_COLOR = "extra_color"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_card_confirmation)

        val root = findViewById<FrameLayout>(R.id.rootCardConfirmation)
        val btnBack = findViewById<TextView>(R.id.btnBackCard)

        val colorHex = intent.getStringExtra(EXTRA_COLOR) ?: "#FFFFFF"
        root.setBackgroundColor(colorHex.toColorInt())

        val isBlackCard = colorHex.equals("#000000", ignoreCase = true)
        btnBack.setTextColor(if (isBlackCard) "#FFFFFF".toColorInt() else "#000000".toColorInt())

        btnBack.setOnClickListener { finish() }
    }
}
