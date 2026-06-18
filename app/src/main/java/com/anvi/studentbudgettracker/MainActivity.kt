package com.anvi.studentbudgettracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Alignment
import androidx.compose.material3.ExperimentalMaterial3Api
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BudgetTrackerApp()
        }
    }
}

data class Expense(
    val title: String,
    val amount: Double,
    val category: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetTrackerApp() {

    val context = LocalContext.current

    val sharedPreferences =
        context.getSharedPreferences(
            "BudgetTracker",
            Context.MODE_PRIVATE
        )

    val gson = Gson()

    var budget by remember {
        mutableStateOf(
            sharedPreferences.getString(
                "budget",
                ""
            ) ?: ""
        )
    }
    var expenseTitle by remember { mutableStateOf("") }
    var expenseAmount by remember { mutableStateOf("") }
    var errorMessage by remember {
        mutableStateOf("")
    }
    var selectedCategory by remember {
        mutableStateOf("Food")
    }
    val categories = listOf(
        "Food",
        "Travel",
        "Shopping",
        "Education",
        "Other"
    )

    var expanded by remember {
        mutableStateOf(false)
    }

    var expenses by remember {

        val savedExpenses =
            sharedPreferences.getString(
                "expenses",
                null
            )

        val expenseList: List<Expense> =
            if (savedExpenses != null) {

                val type =
                    object : TypeToken<List<Expense>>() {}.type

                gson.fromJson<List<Expense>>(
                    savedExpenses,
                    type
                ) ?: emptyList()

            } else {
                emptyList()
            }

        mutableStateOf(expenseList)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {

        Text(
            text = "💰 Student Budget Tracker",
            fontSize = 24.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = budget,
            onValueChange = {
                budget = it

                sharedPreferences.edit()
                    .putString("budget", it)
                    .apply()
            },
            label = { Text("Monthly Budget") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = expenseTitle,
            onValueChange = { expenseTitle = it },
            label = { Text("Expense Name") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = expenseAmount,
            onValueChange = { expenseAmount = it },
            label = { Text("Amount") },
            modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = {
                expanded = !expanded
            }
        ) {

            val selectedCategoryIcon = when (selectedCategory) {
                "Food" -> "🍕"
                "Travel" -> "✈️"
                "Shopping" -> "🛍️"
                "Education" -> "🎓"
                else -> "📦"
            }

            OutlinedTextField(
                value = "$selectedCategoryIcon $selectedCategory",
                onValueChange = {},
                readOnly = true,
                label = { Text("Category") },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                }
            ) {

                categories.forEach { category ->

                    DropdownMenuItem(
                        text = {

                            val categoryIcon = when (category) {
                                "Food" -> "🍕"
                                "Travel" -> "✈️"
                                "Shopping" -> "🛍️"
                                "Education" -> "🎓"
                                else -> "📦"
                            }

                            Text("$categoryIcon $category")
                        },
                        onClick = {
                            selectedCategory = category
                            expanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (errorMessage.isNotEmpty()) {
            Text(
                text = errorMessage,
                color = Color.Red
            )

            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(
            onClick = {
                val amount = expenseAmount.toDoubleOrNull()

                if (
                    expenseTitle.isNotBlank()
                    && amount != null
                    && amount > 0
                ) {

                    errorMessage = ""
                    val updatedExpenses =
                        expenses + Expense(
                            expenseTitle,
                            amount,
                            selectedCategory
                        )

                    expenses = updatedExpenses

                    sharedPreferences.edit()
                        .putString(
                            "expenses",
                            gson.toJson(updatedExpenses)
                        )
                        .apply()

                    expenseTitle = ""
                    expenseAmount = ""
                } else {

                    errorMessage =
                        "Please enter a valid expense name and amount greater than 0"
                }

            }
        ) {
            Text("Add Expense")
        }

        Button(
            onClick = {
                expenses = emptyList()

                sharedPreferences.edit()
                    .remove("expenses")
                    .apply()
            }
        ) {
            Text("Clear Expenses")
        }

        Button(
            colors = ButtonDefaults.buttonColors(
                containerColor = androidx.compose.ui.graphics.Color.Red
            ),
            onClick = {
                expenses = emptyList()
                budget = ""

                sharedPreferences.edit()
                    .remove("budget")
                    .remove("expenses")
                    .apply()
            }
        ) {
            Text("Reset Everything")
        }

        Spacer(modifier = Modifier.height(16.dp))

        val totalSpent = expenses.sumOf { it.amount }

        val remaining =
            (budget.toDoubleOrNull() ?: 0.0) - totalSpent

        val budgetValue = budget.toDoubleOrNull() ?: 0.0

        val progress =
            if (budgetValue > 0)
                (totalSpent / budgetValue).toFloat()
            else
                0f
        Text(
            text = "Budget Usage",
            fontSize = 16.sp
        )

        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Used ${(progress * 100).toInt()}% of budget",
            fontSize = 14.sp
        )

        Text(
            text = "Total Expenses: ${expenses.size}",
            fontSize = 18.sp
        )

        Text(
            text = "Total Spent: ₹$totalSpent",
            fontSize = 18.sp
        )

        Text(
            text = "Remaining: ₹$remaining",
            color =
                if (remaining < 0)
                    androidx.compose.ui.graphics.Color.Red
                else
                    androidx.compose.ui.graphics.Color.Black,
            fontSize = 18.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Expense Distribution",
            fontSize = 20.sp
        )

        ExpensePieChart(expenses)

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("🟠 Food")
            Text("🔵 Travel")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text("🩷 Shopping")
            Text("🟣 Education")
            Text("⚫ Other")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column {

            expenses.forEach { expense ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column {

                            Text(expense.title)

                            Text("₹${expense.amount}")
                            val categoryIcon = when (expense.category) {
                                "Food" -> "🍕"
                                "Travel" -> "✈️"
                                "Shopping" -> "🛍️"
                                "Education" -> "🎓"
                                else -> "📦"
                            }

                            Text("$categoryIcon ${expense.category}")
                        }

                        TextButton(
                            onClick = {
                                val updatedExpenses = expenses - expense
                                expenses = updatedExpenses

                                sharedPreferences.edit()
                                    .putString(
                                        "expenses",
                                        gson.toJson(updatedExpenses)
                                    )
                                    .apply()
                            }
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpensePieChart(expenses: List<Expense>) {

    val foodTotal =
        expenses.filter { it.category == "Food" }
            .sumOf { it.amount }

    val travelTotal =
        expenses.filter { it.category == "Travel" }
            .sumOf { it.amount }

    val shoppingTotal =
        expenses.filter { it.category == "Shopping" }
            .sumOf { it.amount }

    val educationTotal =
        expenses.filter { it.category == "Education" }
            .sumOf { it.amount }

    val otherTotal =
        expenses.filter { it.category == "Other" }
            .sumOf { it.amount }

    val total =
        foodTotal +
                travelTotal +
                shoppingTotal +
                educationTotal +
                otherTotal

    if (total == 0.0) return

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(160.dp)
        ) {

            var startAngle = 0f

            val slices = listOf(
                foodTotal to Color(0xFFFF9800),      // Orange
                travelTotal to Color(0xFF2196F3),    // Blue
                shoppingTotal to Color(0xFFE91E63),  // Pink
                educationTotal to Color(0xFF9C27B0), // Purple
                otherTotal to Color(0xFF607D8B)      // Blue Grey
            )

            slices.forEach { (value, color) ->

                if (value > 0) {

                    val sweepAngle =
                        ((value / total) * 360).toFloat()

                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        topLeft = Offset.Zero,
                        size = Size(size.width, size.height)
                    )

                    startAngle += sweepAngle
                }
            }
        }
    }
}