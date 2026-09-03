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
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import fr.thirdwolf.escrime_score.databinding.SettingsBinding

class SettingsActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "escrime_score_state"
        private const val KEY_WEAPON = "weapon"
        private val WEAPONS = listOf("foil", "epee", "sabre")
    }

    private lateinit var binding: SettingsBinding
    private var currentWeapon = "foil"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = SettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.btnBackSettings.setOnClickListener { finish() }

        setupWeaponSetting()
    }

    private fun setupWeaponSetting() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentWeapon = prefs.getString(KEY_WEAPON, currentWeapon) ?: currentWeapon

        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item_selected,
            resources.getStringArray(R.array.weapon_choices)
        )
        adapter.setDropDownViewResource(R.layout.spinner_item_dropdown)
        binding.spinnerWeapon.adapter = adapter

        // Positionne la liste déroulante sur l'arme actuellement choisie
        binding.spinnerWeapon.setSelection(WEAPONS.indexOf(currentWeapon).coerceAtLeast(0), false)

        binding.spinnerWeapon.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                currentWeapon = WEAPONS[position]
                getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_WEAPON, currentWeapon)
                    .apply()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
}
