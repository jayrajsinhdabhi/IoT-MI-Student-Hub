package ca.sheridan.studenthub

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.widget.doAfterTextChanged
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.lifecycleScope
import ca.sheridan.studenthub.databinding.ActivityTaxBinding
import java.io.IOException
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject

class TaxCalculatorActivity : ComponentActivity() {
    private lateinit var ui: ActivityTaxBinding
    private val profilesKey = stringPreferencesKey("ontario_tax_profiles_2026")
    private val calculator = TaxCalculator()
    private val currency = NumberFormat.getCurrencyInstance(Locale.CANADA)
    private lateinit var fields: Map<String, EditText>
    private var loaded: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ui = ActivityTaxBinding.inflate(layoutInflater)
        setContentView(ui.root)
        loaded = savedInstanceState?.getString("loaded")
        fields = mapOf("income" to ui.income, "wage" to ui.wage, "hours" to ui.hours,
            "weeks" to ui.weeks, "tuition" to ui.tuition, "federalPrior" to ui.federalPrior,
            "ontarioPrior" to ui.ontarioPrior, "rrsp" to ui.rrsp)
        fields.values.forEach { it.doAfterTextChanged { render() } }
        ui.hourly.setOnCheckedChangeListener { _, _ -> render() }
        ui.classroom.setOnCheckedChangeListener { _, _ -> render() }
        ui.slider.addOnChangeListener { _, _, _ -> render() }
        ui.save.setOnClickListener { save() }
        ui.load.setOnClickListener { chooseProfile() }
        ui.refresh.setOnClickListener { withProfiles { data -> loaded?.let { restore(it, data) } } }
        ui.delete.setOnClickListener { loaded?.let { confirmDelete(it) } }
        ui.resources.setOnClickListener { showResources() }
        render()
    }

    override fun onRestoreInstanceState(state: Bundle) {
        super.onRestoreInstanceState(state)
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("loaded", loaded)
        super.onSaveInstanceState(outState)
    }

    private fun amount(field: EditText): Double {
        val text = field.text.toString()
        return if (text.isBlank()) 0.0 else text.toDoubleOrNull() ?: Double.NaN
    }

    private fun render(): Boolean {
        val hourly = ui.hourly.isChecked
        val hourlyFields = listOf(ui.wage, ui.hours, ui.weeks)
        hourlyFields.forEach { it.visibility = if (hourly) View.VISIBLE else View.GONE }
        ui.income.visibility = if (hourly) View.GONE else View.VISIBLE
        ui.refresh.isEnabled = loaded != null
        ui.delete.isEnabled = loaded != null
        val pct = ui.slider.value.toInt()
        ui.multiplier.text = "What-if income · $pct%"
        for (field in fields.values.filter { it.visibility == View.VISIBLE }) {
            val value = amount(field)
            val max = when (field) { ui.hours -> 168.0; ui.weeks -> 52.0; else -> 1e12 }
            if (!value.isFinite() || value !in 0.0..max) {
                field.error = "Enter a number between 0 and ${max.toLong()}"
                ui.result.text = "Check the highlighted input."
                return false
            }
            field.error = null
        }
        val annual = if (hourly) amount(ui.wage) * amount(ui.hours) * amount(ui.weeks) else amount(ui.income)
        val r = calculator.calculate(annual * pct / 100, amount(ui.tuition), amount(ui.federalPrior),
            amount(ui.ontarioPrior), amount(ui.rrsp), ui.classroom.isChecked)
        ui.result.text = buildString {
            fun line(label: String, value: Double) { appendLine("$label: ${currency.format(value)}") }
            appendLine(if (ui.classroom.isChecked) "Classroom scenario" else "2026 employment tax estimate")
            line("Base annual earnings", annual)
            line("Simulated earnings", r.gross)
            line("Base CPP", r.baseCpp)
            line("Enhanced CPP including CPP2", r.enhancedCpp)
            line("EI premiums", r.ei)
            line("Taxable income", r.taxable)
            line("Federal income tax", r.federal)
            line("Ontario tax including health premium", r.ontario)
            line("Health premium included above", r.premium)
            line("Total annual income tax", r.federal + r.ontario)
            appendLine()
            line("Federal tuition tax reduction", r.federalTuitionCredit)
            line("Ontario tuition credit (legacy only)", r.ontarioTuitionCredit)
            line("Federal tuition amount carried if no transfer", r.federalCarry)
            line("Maximum current-year amount transferable to an eligible parent or spouse", r.transferable)
            line("Federal carryforward after maximum transfer", r.federalCarry - r.transferable)
            line("Remaining Ontario legacy tuition amount", r.ontarioCarry)
            line("New RRSP room earned for 2027 before pension adjustments", r.newRoom)
            append("2026 RRSP dollar limit: $33,810. 2027 limit: $35,390. Your personal deduction limit is on your CRA notice of assessment.")
        }
        return true
    }

    private fun snapshot() = JSONObject().apply {
        fields.forEach { (key, field) -> put(key, field.text.toString()) }
        put("hourly", ui.hourly.isChecked)
        put("classroom", ui.classroom.isChecked)
        put("percent", ui.slider.value.toInt())
    }

    private fun restore(name: String, profiles: JSONObject) {
        val p = profiles.optJSONObject(name)
        if (p == null) { message("Profile no longer exists"); return }
        loaded = name
        ui.name.setText(name)
        fields.forEach { (key, field) -> field.setText(p.optString(key)) }
        ui.hourly.isChecked = p.optBoolean("hourly")
        ui.classroom.isChecked = p.optBoolean("classroom")
        ui.slider.value = p.optInt("percent", 100).coerceIn(10,200).toFloat()
        render()
    }

    private fun withProfiles(action: (JSONObject) -> Unit) {
        lifecycleScope.launch {
            try { action(JSONObject(profileStore.data.first()[profilesKey] ?: "{}")) }
            catch (e: IOException) { message("Could not read saved profiles") }
        }
    }

    private fun chooseProfile() = withProfiles { profiles ->
        val names = profiles.keys().asSequence().sorted().toList().toTypedArray()
        if (names.isEmpty()) message("No tax profiles saved yet")
        else AlertDialog.Builder(this).setTitle("Load tax profile").setItems(names) { _, i ->
            restore(names[i], profiles)
        }.show()
    }

    private fun save() {
        val name = ui.name.text.toString().trim()
        if (name.isEmpty()) { ui.name.error = "Enter a profile name"; return }
        if (!render()) return
        val profile = snapshot()
        withProfiles { all ->
            if (all.has(name) && name != loaded) {
                AlertDialog.Builder(this).setMessage("Replace the saved profile for $name?")
                    .setNegativeButton("Cancel", null).setPositiveButton("Replace") { _, _ -> write(name, profile) }.show()
            } else write(name, profile)
        }
    }

    private fun confirmDelete(name: String) {
        AlertDialog.Builder(this).setMessage("Delete the saved profile for $name?")
            .setNegativeButton("Cancel", null).setPositiveButton("Delete") { _, _ -> write(name, null) }.show()
    }

    private fun write(name: String, profile: JSONObject?) {
        lifecycleScope.launch {
            try {
                profileStore.edit { prefs ->
                    val profiles = JSONObject(prefs[profilesKey] ?: "{}")
                    if (profile == null) profiles.remove(name) else profiles.put(name, profile)
                    prefs[profilesKey] = profiles.toString()
                }
                if (profile == null) {
                    loaded = null
                    ui.name.text.clear()
                    fields.values.forEach { it.text.clear() }
                    ui.hourly.isChecked = false
                    ui.classroom.isChecked = false
                    ui.slider.value = 100f
                } else loaded = name
                render()
                message(if (profile == null) "Profile deleted" else "Profile saved")
            } catch (e: IOException) { message("Could not update saved profiles") }
        }
    }

    private fun showResources() {
        val cra = "https://www.canada.ca/en/revenue-agency/services/"
        val links = mapOf(
            "CRA income tax rates" to (cra + "tax/individuals/frequently-asked-questions-individuals/canadian-income-tax-rates-individuals-current-previous-years.html"),
            "T2202 certificate" to (cra + "forms-publications/forms/t2202.html"),
            "P105 Students and income tax" to (cra + "forms-publications/publications/p105.html"),
            "CRA RRSP limits and YMPE" to (cra + "tax/registered-plans-administrators/pspa/mp-rrsp-dpsp-tfsa-limits-ympe.html"),
            "TurboTax Canada calculator" to "https://turbotax.intuit.ca/tax-resources/canada-income-tax-calculator",
            "Material slider reference" to "https://developer.android.com/reference/com/google/android/material/slider/Slider"
        )
        val names = links.keys.toTypedArray()
        AlertDialog.Builder(this).setItems(names) { _, index ->
            try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(links.getValue(names[index])))) }
            catch (e: ActivityNotFoundException) { message("Install a browser to open this resource") }
        }.show()
    }

    private fun message(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}
