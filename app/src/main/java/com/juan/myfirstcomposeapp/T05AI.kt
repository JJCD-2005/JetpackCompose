package com.juan.myfirstcomposeapp

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.ByteArrayOutputStream

// --- MODELOS API ---
data class GroqContent(val type: String, val text: String? = null, val image_url: GroqImageUrl? = null)
data class GroqImageUrl(val url: String)
data class GroqMessage(val role: String, val content: Any)
data class GroqRequest(val messages: List<GroqMessage>, val model: String = "llama-3.2-11b-vision-preview")
data class GroqResponse(val choices: List<GroqChoice>)
data class GroqChoice(val message: GroqMessage)

interface GroqApiService {
    @POST("openai/v1/chat/completions")
    suspend fun getCompletion(@Header("Authorization") authHeader: String, @Body request: GroqRequest): GroqResponse
}

object GroqApiClient {
    private const val BASE_URL = "https://api.groq.com/"
    val service: GroqApiService by lazy {
        Retrofit.Builder().baseUrl(BASE_URL).addConverterFactory(GsonConverterFactory.create()).build().create(GroqApiService::class.java)
    }
}

// --- VIEWMODEL ---
class T05AIViewModel : ViewModel() {
    var recipeText by mutableStateOf("Captura una foto o escribe tus ingredientes.")
    var isLoading by mutableStateOf(false)
    val apiKey = "TU_API_KEY_AQUI" // No pegues la llave real aquí

    fun analyzeIngredientsImage(bitmap: Bitmap) {
        viewModelScope.launch {
            isLoading = true
            try {
                // REDIMENSIONAR IMAGEN ANTES DE ENVIAR (Para evitar Error 400)
                val resizedBitmap = resizeBitmap(bitmap, 800)
                val base64Image = bitmapToBase64(resizedBitmap)

                val contentList = listOf(
                    GroqContent(type = "text", text = "Lista los ingredientes y sugiere una receta corta."),
                    GroqContent(type = "image_url", image_url = GroqImageUrl("data:image/jpeg;base64,$base64Image"))
                )
                val request = GroqRequest(messages = listOf(GroqMessage("user", contentList)))
                val response = GroqApiClient.service.getCompletion(apiKey, request)
                recipeText = response.choices.first().message.content.toString()
            } catch (e: Exception) {
                recipeText = "Error 400/API: El archivo es muy grande o la clave falló. Intenta de nuevo."
            } finally { isLoading = false }
        }
    }

    fun fetchRecipeFromText(ingredients: String) {
        if (ingredients.isBlank()) return
        viewModelScope.launch {
            isLoading = true
            try {
                val request = GroqRequest(
                    messages = listOf(GroqMessage("system", "Eres un chef."), GroqMessage("user", "Receta: $ingredients")),
                    model = "llama-3.3-70b-versatile"
                )
                val response = GroqApiClient.service.getCompletion(apiKey, request)
                recipeText = response.choices.first().message.content.toString()
            } catch (e: Exception) { recipeText = "Error: ${e.localizedMessage}" }
            finally { isLoading = false }
        }
    }

    private fun resizeBitmap(source: Bitmap, maxLength: Int): Bitmap {
        val outWidth: Int
        val outHeight: Int
        if (source.width > source.height) {
            outWidth = maxLength
            outHeight = (maxLength.toFloat() / source.width * source.height).toInt()
        } else {
            outHeight = maxLength
            outWidth = (maxLength.toFloat() / source.height * source.width).toInt()
        }
        return Bitmap.createScaledBitmap(source, outWidth, outHeight, true)
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 50, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}

// --- SCREEN ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun T05AIScreen(navController: NavHostController) {
    val vm: T05AIViewModel = viewModel()
    val context = LocalContext.current
    var ingredientInput by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) {
        it?.let { vm.analyzeIngredientsImage(it) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) cameraLauncher.launch()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Taller 5: IA Visión") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Asistente de Cocina", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            val permissionCheck = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
                            if (permissionCheck == PackageManager.PERMISSION_GRANTED) cameraLauncher.launch()
                            else permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !vm.isLoading
                    ) {
                        Icon(Icons.Default.PhotoCamera, null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("TOMAR FOTO")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(value = ingredientInput, onValueChange = { ingredientInput = it }, modifier = Modifier.fillMaxWidth(), label = { Text("O escribe ingredientes") })
                    TextButton(onClick = { vm.fetchRecipeFromText(ingredientInput) }, modifier = Modifier.align(Alignment.End)) {
                        Icon(Icons.Default.RestaurantMenu, null)
                        Text("GENERAR")
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            if (vm.isLoading) CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            else Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Resultado:", fontWeight = FontWeight.Bold)
                    Text(text = vm.recipeText)
                }
            }
        }
    }
}