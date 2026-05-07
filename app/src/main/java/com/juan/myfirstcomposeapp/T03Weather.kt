package com.juan.myfirstcomposeapp

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// --- 1. MODELOS DE DATOS (Basados en JSON real de OpenWeather) ---
data class WeatherResponse(
    val main: MainData,
    val weather: List<WeatherDescription>,
    val name: String
)
data class MainData(val temp: Double)
data class WeatherDescription(val description: String)

// --- 2. INTERFAZ DE SERVICIO ---
interface OpenWeatherApiService {
    @GET("data/2.5/weather")
    suspend fun getCurrentWeather(
        @Query("q") city: String,
        @Query("appid") apiKey: String,
        @Query("units") units: String = "metric", // Metric = Celsius
        @Query("lang") lang: String = "es"      // Respuestas en español
    ): WeatherResponse
}

// --- 3. VIEWMODEL (Lógica Automática) ---
class WeatherViewModel : ViewModel() {
    private val _temp = MutableStateFlow("--°C")
    val temp: StateFlow<String> = _temp

    private val _estado = MutableStateFlow("Cargando...")
    val estado: StateFlow<String> = _estado

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val apiService = Retrofit.Builder()
        .baseUrl("https://api.openweathermap.org/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(OpenWeatherApiService::class.java)

    init {
        // Ejecución automática al abrir la pantalla
        consultarClimaReal()
    }

    fun consultarClimaReal() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // REEMPLAZAR con tu API KEY de OpenWeatherMap
                val response = apiService.getCurrentWeather("Pereira,CO", "e4bea7e35b4345bd51834a0c5a2ce24f")

                _temp.value = "${response.main.temp.toInt()}°C"
                _estado.value = response.weather[0].description.replaceFirstChar { it.uppercase() }
            } catch (e: Exception) {
                _estado.value = "Error de conexión"
            } finally {
                _isLoading.value = false
            }
        }
    }
}

// --- 4. UI ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun T03WeatherScreen(navController: NavHostController) {
    val viewModel: WeatherViewModel = viewModel()
    val temperatura by viewModel.temp.collectAsState()
    val estadoClima by viewModel.estado.collectAsState()
    val estaCargando by viewModel.isLoading.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Módulo 03: Clima en Pereira") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (estaCargando) {
                CircularProgressIndicator()
            } else {
                Card(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Thermostat,
                            contentDescription = null,
                            modifier = Modifier.size(80.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Pereira, Risaralda", style = MaterialTheme.typography.titleLarge)

                        // Muestra solo lo que pediste: Temperatura y Estado
                        Text(
                            text = temperatura,
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = estadoClima,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.Gray
                        )

                        Spacer(modifier = Modifier.height(30.dp))
                        Button(onClick = { viewModel.consultarClimaReal() }) {
                            Text("Actualizar")
                        }
                    }
                }
            }
        }
    }
}