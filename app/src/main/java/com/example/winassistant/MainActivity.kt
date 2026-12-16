package com.example.winassistant

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import kotlin.math.max

class MainActivity : Activity() {

    private val games = listOf(
        "Aviator", "Mines", "Plinko", "Dice", "Crash", "Other"
    )

    private val prefs by lazy {
        getSharedPreferences("win_assistant", Context.MODE_PRIVATE)
    }

    private lateinit var root: LinearLayout
    private lateinit var historyText: TextView
    private lateinit var statsText: TextView
    private lateinit var gameSpinner: Spinner
    private lateinit var resultInput: EditText

    private val df = DecimalFormat("0.00")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildInterface()
        refreshHistory()
    }

    private fun buildInterface() {
        val scroll = ScrollView(this)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 32)
            setBackgroundColor(0xFFF3F6F5.toInt())
        }

        scroll.addView(root)
        setContentView(scroll)

        addText("1WIN ASSISTANT", 26f, true, 0xFF176B5B.toInt())
        addText(
            "Manual game tracker, probability calculators and bankroll manager",
            14f
        )

        addDivider()

        addText("GAME RESULT TRACKER", 19f, true)

        gameSpinner = Spinner(this)
        gameSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            games
        )
        root.addView(gameSpinner)

        resultInput = edit("Enter result (example: 2.5x, Win, 7)")
        root.addView(resultInput)

        addButton("SAVE GAME RESULT") {
            saveResult()
        }

        addText("GAME STATISTICS", 18f, true)
        statsText = addText("No results recorded yet.", 14f)

        addButton("REFRESH STATISTICS") {
            refreshHistory()
        }

        addDivider()

        addText("MINES PROBABILITY CALCULATOR", 19f, true)
        addText("Calculate the chance that all selected tiles are safe.", 13f)

        val minesInput = edit("Number of mines (1-24)")
        val picksInput = edit("Number of tiles to select (1-25)")
        root.addView(minesInput)
        root.addView(picksInput)

        val minesResult = addText("Probability will appear here.", 14f)

        addButton("CALCULATE MINES PROBABILITY") {
            val mines = minesInput.text.toString().toIntOrNull()
            val picks = picksInput.text.toString().toIntOrNull()

            if (mines == null || picks == null ||
                mines !in 1..24 || picks !in 1..25 ||
                picks > 25 - mines
            ) {
                minesResult.text = "Enter valid numbers. Mines: 1-24; picks must be possible."
            } else {
                var probability = 1.0
                for (i in 0 until picks) {
                    probability *= (25 - mines - i).toDouble() /
                        (25 - i).toDouble()
                }

                minesResult.text =
                    "Chance all $picks tiles are safe: ${df.format(probability * 100)}%"
            }
        }

        addDivider()

        addText("DICE PROBABILITY CALCULATOR", 19f, true)
        addText("Enter the estimated win chance shown by the game.", 13f)

        val diceInput = edit("Win probability percentage (0-100)")
        root.addView(diceInput)

        val diceResult = addText("Results will appear here.", 14f)

        addButton("CALCULATE DICE PROBABILITY") {
            val chance = diceInput.text.toString().toDoubleOrNull()

            if (chance == null || chance !in 0.0..100.0) {
                diceResult.text = "Enter a percentage between 0 and 100."
            } else {
                diceResult.text =
                    "Win chance: ${df.format(chance)}%\n" +
                    "Loss chance: ${df.format(100.0 - chance)}%"
            }
        }

        addDivider()

        addText("PLINKO EXPECTED RETURN", 19f, true)
        addText("This is a mathematical estimate, not a prediction.", 13f)

        val betInput = edit("Bet amount")
        val multiplierInput = edit("Payout multiplier (example: 2)")
        val chanceInput = edit("Chance of this payout (%)")

        root.addView(betInput)
        root.addView(multiplierInput)
        root.addView(chanceInput)

        val plinkoResult = addText("Expected return will appear here.", 14f)

        addButton("CALCULATE EXPECTED RETURN") {
            val bet = betInput.text.toString().toDoubleOrNull()
            val multiplier = multiplierInput.text.toString().toDoubleOrNull()
            val chance = chanceInput.text.toString().toDoubleOrNull()

            if (bet == null || multiplier == null || chance == null ||
                bet <= 0 || multiplier < 0 || chance !in 0.0..100.0
            ) {
                plinkoResult.text = "Enter valid positive amounts and a chance from 0 to 100."
            } else {
                val expected = bet * multiplier * chance / 100.0
                val net = expected - bet

                plinkoResult.text =
                    "Expected gross return: ${df.format(expected)}\n" +
                    "Expected net result: ${df.format(net)}"
            }
        }

        addDivider()

        addText("BANKROLL TRACKER", 19f, true)

        val bankrollInput = edit("Current bankroll amount")
        val stakeInput = edit("Stake amount")
        root.addView(bankrollInput)
        root.addView(stakeInput)

        val bankrollResult = addText(
            "Saved bankroll: ${df.format(getBankroll())}",
            15f,
            true
        )

        addButton("SAVE BANKROLL") {
            val amount = bankrollInput.text.toString().toDoubleOrNull()

            if (amount == null || amount < 0) {
                bankrollResult.text = "Enter a valid bankroll amount."
            } else {
                saveBankroll(amount)
                bankrollResult.text = "Saved bankroll: ${df.format(amount)}"
            }
        }

        addButton("RECORD WIN") {
            updateBankroll(stakeInput, bankrollResult, true)
        }

        addButton("RECORD LOSS") {
            updateBankroll(stakeInput, bankrollResult, false)
        }

        addDivider()

        addText("RECENT GAME HISTORY", 19f, true)
        historyText = addText("No history yet.", 14f)

        addButton("CLEAR GAME HISTORY") {
            prefs.edit().remove("history").apply()
            refreshHistory()
        }

        addDivider()

        addText("RESPONSIBLE GAMBLING", 19f, true)
        addText(
            "• Set a budget before playing.\n" +
            "• Never chase losses.\n" +
            "• Take regular breaks.\n" +
            "• Never gamble money needed for essentials.\n" +
            "• Stop if gambling stops being enjoyable.\n\n" +
            "Important: Aviator, Mines, Plinko, Dice and Crash " +
            "outcomes are random. Past results cannot reliably " +
            "predict future results. This app does not provide " +
            "guaranteed predictions or connect to 1win.",
            14f
        )
    }

    private fun addText(
        value: String,
        size: Float = 15f,
        bold: Boolean = false,
        color: Int = 0xFF26332F.toInt()
    ): TextView {
        val text = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            setPadding(0, 10, 0, 10)
            if (bold) setTypeface(null, Typeface.BOLD)
        }

        root.addView(text)
        return text
    }

    private fun edit(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 15f
            setSingleLine(true)
            setPadding(16, 12, 16, 12)
            background = getDrawable(android.R.drawable.edit_text)
        }
    }

    private fun addButton(label: String, action: () -> Unit) {
        val button = Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF176B5B.toInt())
            setOnClickListener { action() }
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(0, 8, 0, 8)
        root.addView(button, params)
    }

    private fun addDivider() {
        val line = View(this).apply {
            setBackgroundColor(0xFFCCD8D3.toInt())
        }

        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            2
        )
        params.setMargins(0, 18, 0, 18)
        root.addView(line, params)
    }

    private fun saveResult() {
        val result = resultInput.text.toString().trim()

        if (result.isEmpty()) {
            Toast.makeText(this, "Enter a game result first.", Toast.LENGTH_SHORT).show()
            return
        }

        val history = getHistory()
        val item = JSONObject().apply {
            put("game", gameSpinner.selectedItem.toString())
            put("result", result)
            put("time", System.currentTimeMillis())
        }

        history.put(item)
        prefs.edit().putString("history", history.toString()).apply()

        resultInput.text.clear()
        refreshHistory()

        Toast.makeText(this, "Result saved.", Toast.LENGTH_SHORT).show()
    }

    private fun getHistory(): JSONArray {
        return try {
            JSONArray(prefs.getString("history", "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun refreshHistory() {
        if (!::historyText.isInitialized || !::statsText.isInitialized) return

        val history = getHistory()
        val counts = mutableMapOf<String, Int>()

        val lines = StringBuilder()

        for (i in history.length() - 1 downTo 0) {
            val item = history.optJSONObject(i) ?: continue
            val game = item.optString("game", "Other")
            val result = item.optString("result", "")

            counts[game] = (counts[game] ?: 0) + 1

            lines.append("${game}: ${result}\n")
        }

        historyText.text = if (lines.isEmpty()) {
            "No history recorded yet."
        } else {
            lines.toString()
        }

        statsText.text = if (counts.isEmpty()) {
            "No results recorded yet."
        } else {
            counts.entries.joinToString("\n") {
                "${it.key}: ${it.value} recorded result(s)"
            }
        }
    }

    private fun getBankroll(): Double {
        return prefs.getFloat("bankroll", 0f).toDouble()
    }

    private fun saveBankroll(amount: Double) {
        prefs.edit().putFloat("bankroll", amount.toFloat()).apply()
    }

    private fun updateBankroll(
        stakeInput: EditText,
        output: TextView,
        isWin: Boolean
    ) {
        val stake = stakeInput.text.toString().toDoubleOrNull()

        if (stake == null || stake <= 0) {
            output.text = "Enter a valid stake amount."
            return
        }

        val current = getBankroll()

        if (!isWin && stake > current) {
            output.text = "Your stake is greater than your saved bankroll."
            return
        }

        val updated = if (isWin) current + stake else max(0.0, current - stake)

        saveBankroll(updated)

        output.text = "Updated bankroll: ${df.format(updated)}"
    }
}
