package com.example.calculadoradeprestamo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calculadoradeprestamo.ui.theme.CalculadoraDePrestamoTheme
import java.util.Locale
import kotlin.math.pow

sealed class Screen {
    object Form : Screen()
    data class Result(
        val cuotaMensual: Double,
        val montoOriginal: Double,
        val interesTotal: Double
    ) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalculadoraDePrestamoTheme {
                var currentScreen by remember { mutableStateOf<Screen>(Screen.Form) }
                val myGreen = Color(0xFF4CAF50)

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    when (val screen = currentScreen) {
                        is Screen.Form -> LoanFormScreen(
                            onCalculate = { cuota, monto, interes ->
                                currentScreen = Screen.Result(cuota, monto, interes)
                            },
                            myGreen = myGreen
                        )
                        is Screen.Result -> ResultScreen(
                            data = screen,
                            onBack = { currentScreen = Screen.Form },
                            myGreen = myGreen
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoanFormScreen(onCalculate: (Double, Double, Double) -> Unit, myGreen: Color) {
    var montoStr by remember { mutableStateOf("") }
    var plazoStr by remember { mutableStateOf("") }
    var esAnios by remember { mutableStateOf(true) }
    var tasaAnualStr by remember { mutableStateOf("") }

    val monto = montoStr.toDoubleOrNull() ?: 0.0
    val isMontoValid = monto > 0 && (if (montoStr.contains(".")) montoStr.substringAfter(".").length <= 2 else true)
    
    val plazo = plazoStr.toIntOrNull() ?: 0
    val isPlazoValid = plazo > 0
    
    val tasaAnual = tasaAnualStr.toDoubleOrNull() ?: 0.0
    val isTasaValid = tasaAnual >= 0
    
    val canCalculate = isMontoValid && isPlazoValid && isTasaValid

    Scaffold(
        containerColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Calculadora de Préstamo", fontWeight = FontWeight.Bold, color = Color.Black) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Column {
                    OutlinedTextField(
                        value = montoStr,
                        onValueChange = { 
                            if (it.isEmpty() || it.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                montoStr = it
                            }
                        },
                        label = { Text("Monto del Préstamo", color = Color.Black) },
                        prefix = { Text("S/ ", color = Color.Black) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = myGreen,
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor = Color.Black,
                            unfocusedLabelColor = Color.Black
                        )
                    )
                    
                    val sliderValue = remember(monto) {
                        val minVal = 1000.0
                        val maxVal = 100000.0
                        if (monto <= minVal) 0f 
                        else if (monto >= maxVal) 1f
                        else ((kotlin.math.log2(monto) - kotlin.math.log2(minVal)) / 
                              (kotlin.math.log2(maxVal) - kotlin.math.log2(minVal))).toFloat()
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Min", color = Color.Black)
                        Slider(
                            value = sliderValue,
                            onValueChange = {
                                val minVal = 1000.0
                                val maxVal = 100000.0
                                val logMin = kotlin.math.log2(minVal)
                                val logMax = kotlin.math.log2(maxVal)
                                val rawValue = 2.0.pow(logMin + it.toDouble() * (logMax - logMin))
                                
                                val p = 2
                                val log10Value = kotlin.math.log10(rawValue)
                                val exponent = kotlin.math.floor(log10Value).toInt()
                                val factor = 10.0.pow((exponent - p + 1).toDouble())
                                val rounded = kotlin.math.round(rawValue / factor) * factor
                                montoStr = if (factor >= 1.0) {
                                    String.format(Locale.US, "%.0f", rounded)
                                } else {
                                    val decimals = kotlin.math.max(0, -(exponent - p + 1))
                                    String.format(Locale.US, "%.${decimals}f", rounded)
                                }
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = myGreen,
                                activeTrackColor = myGreen,
                                inactiveTrackColor = myGreen.copy(alpha = 0.24f)
                            ),
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                        Text("Max", color = Color.Black)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = plazoStr,
                        onValueChange = { 
                            if (it.isEmpty() || it.all { char -> char.isDigit() }) {
                                plazoStr = it
                            }
                        },
                        label = { Text("Plazo", color = Color.Black) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.Black,
                            unfocusedTextColor = Color.Black,
                            focusedBorderColor = myGreen,
                            unfocusedBorderColor = Color.Gray,
                            focusedLabelColor = Color.Black,
                            unfocusedLabelColor = Color.Black
                        )
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { esAnios = true },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (esAnios) myGreen else Color(0xFFE0E0E0),
                                contentColor = if (esAnios) Color.White else Color.DarkGray
                            )
                        ) {
                            Text("Años")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { esAnios = false },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!esAnios) myGreen else Color(0xFFE0E0E0),
                                contentColor = if (!esAnios) Color.White else Color.DarkGray
                            )
                        ) {
                            Text("Meses")
                        }
                    }
                }

                OutlinedTextField(
                    value = tasaAnualStr,
                    onValueChange = { 
                        if (it.isEmpty() || it.matches(Regex("""^\d*\.?\d*$"""))) {
                            tasaAnualStr = it
                        }
                    },
                    label = { Text("Tasa de interés anual", color = Color.Black) },
                    suffix = { Text("%", color = Color.Black) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black,
                        focusedBorderColor = myGreen,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Color.Black,
                        unfocusedLabelColor = Color.Black
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    if (canCalculate) {
                        val mesesTotal = if (esAnios) plazo * 12 else plazo
                        val tasaMensual = (tasaAnual / 12) / 100
                        
                        val cuota = if (tasaMensual > 0) {
                            monto * (tasaMensual * (1 + tasaMensual).pow(mesesTotal)) / ((1 + tasaMensual).pow(mesesTotal) - 1)
                        } else {
                            monto / mesesTotal
                        }
                        
                        val totalPagado = cuota * mesesTotal
                        val interesTotal = totalPagado - monto
                        
                        onCalculate(cuota, monto, interesTotal)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(bottom = 8.dp),
                enabled = canCalculate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = myGreen,
                    contentColor = Color.White,
                    disabledContainerColor = Color.LightGray,
                    disabledContentColor = Color.DarkGray
                )
            ) {
                Text("Calcular Préstamo", fontSize = 18.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(data: Screen.Result, onBack: () -> Unit, myGreen: Color) {
    Scaffold(
        containerColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Resultado del Cálculo", fontWeight = FontWeight.Bold, color = Color.Black) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color.Black
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(24.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                ResultField(label = "Cuota mensual", value = data.cuotaMensual, myGreen = myGreen)
                ResultField(label = "Monto de préstamo", value = data.montoOriginal, myGreen = myGreen)
                ResultField(label = "Intereses totales", value = data.interesTotal, myGreen = myGreen)
            }

            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(bottom = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = myGreen,
                    contentColor = Color.White
                )
            ) {
                Text("Volver", fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun ResultField(label: String, value: Double, myGreen: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            color = Color.Black
        )
        Text(
            text = String.format(Locale.US, "S/ %.2f", value),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = myGreen
        )
    }
}
