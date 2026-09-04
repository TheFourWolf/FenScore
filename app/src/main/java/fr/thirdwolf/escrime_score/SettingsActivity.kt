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
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import fr.thirdwolf.escrime_score.databinding.SettingsBinding

class SettingsActivity : AppCompatActivity() {

    companion object {
        private const val PREFS_NAME = "escrime_score_state"
        private const val KEY_WEAPON = "weapon"
        private const val KEY_SOUND_ENABLED = "sound_vibration_enabled"
        private const val KEY_NAME_RED = "name_red"
        private const val KEY_NAME_GREEN = "name_green"
        private val WEAPONS = listOf("foil", "epee", "sabre")
        private val LANGUAGES = listOf("fr", "en")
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
        binding.rowAbout.setOnClickListener {
            startActivity(android.content.Intent(this, AboutActivity::class.java))
        }

        setupWeaponSetting()
        setupThemeSetting()
        setupLanguageSetting()
        setupSoundSetting()
        setupNamesSetting()
    }

    private fun spinnerAdapter(items: Array<String>): ArrayAdapter<String> {
        val adapter = ArrayAdapter(this, R.layout.spinner_item_selected, items)
        adapter.setDropDownViewResource(R.layout.spinner_item_dropdown)
        return adapter
    }

    // Choix de l'arme
    private fun setupWeaponSetting() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentWeapon = prefs.getString(KEY_WEAPON, currentWeapon) ?: currentWeapon

        binding.spinnerWeapon.adapter = spinnerAdapter(resources.getStringArray(R.array.weapon_choices))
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

    // Thème Auto / Clair / Sombre
    private fun setupThemeSetting() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val themeModes = listOf(EscrimeScoreApp.THEME_AUTO, EscrimeScoreApp.THEME_LIGHT, EscrimeScoreApp.THEME_DARK)
        val currentMode = prefs.getString(EscrimeScoreApp.KEY_THEME_MODE, EscrimeScoreApp.THEME_AUTO)
            ?: EscrimeScoreApp.THEME_AUTO

        binding.spinnerTheme.adapter = spinnerAdapter(resources.getStringArray(R.array.theme_choices))
        binding.spinnerTheme.setSelection(themeModes.indexOf(currentMode).coerceAtLeast(0), false)

        binding.spinnerTheme.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val mode = themeModes[position]
                getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(EscrimeScoreApp.KEY_THEME_MODE, mode)
                    .apply()
                AppCompatDelegate.setDefaultNightMode(EscrimeScoreApp.nightModeFor(mode))
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    // Langue FR / EN
    private fun setupLanguageSetting() {
        binding.spinnerLanguage.adapter = spinnerAdapter(resources.getStringArray(R.array.language_choices))

        val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        val currentLang = if (currentTag.isNotEmpty()) {
            currentTag.substringBefore('-').lowercase()
        } else {
            resources.configuration.locales[0].language.lowercase()
        }
        val initialIndex = LANGUAGES.indexOf(currentLang).let { if (it >= 0) it else LANGUAGES.indexOf("en") }
        binding.spinnerLanguage.setSelection(initialIndex, false)

        binding.spinnerLanguage.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val newTag = LANGUAGES[position]
                val current = AppCompatDelegate.getApplicationLocales().toLanguageTags().substringBefore('-').lowercase()
                if (current != newTag) {
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(newTag))
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    // Son / vibration en fin de temps
    private fun setupSoundSetting() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        binding.switchSound.isChecked = prefs.getBoolean(KEY_SOUND_ENABLED, true)

        binding.switchSound.setOnCheckedChangeListener { _, isChecked ->
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SOUND_ENABLED, isChecked)
                .apply()
        }
    }

    // Noms des tireurs
    private fun setupNamesSetting() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        binding.etNameRed.setText(prefs.getString(KEY_NAME_RED, ""))
        binding.etNameGreen.setText(prefs.getString(KEY_NAME_GREEN, ""))

        binding.etNameRed.addTextChangedListener(simpleTextWatcher { text ->
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NAME_RED, text)
                .apply()
        })
        binding.etNameGreen.addTextChangedListener(simpleTextWatcher { text ->
            getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NAME_GREEN, text)
                .apply()
        })
    }

    private fun simpleTextWatcher(onChanged: (String) -> Unit) = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: Editable?) {
            onChanged(s?.toString() ?: "")
        }
    }
}
