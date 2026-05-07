package com.juan.myfirstcomposeapp.News

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

// --- 1. MODELOS DE DATOS ---
data class NewsArticle(
    val title: String,
    val description: String?,
    val urlToImage: String?
)
data class NewsResponse(val articles: List<NewsArticle>)

// --- 2. SERVICIO API (Retrofit) ---
interface NewsApiService {
    @GET("v2/top-headlines?country=us&apiKey=862129142e154ef59154384b7c4713af")
    suspend fun getTopHeadlines(): NewsResponse
}

object RetrofitClient {
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("User-Agent", "MyFirstComposeApp")
                .build()
            chain.proceed(request)
        }
        .build()

    val apiService: NewsApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://newsapi.org/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NewsApiService::class.java)
    }
}

// --- 3. VIEWMODEL ---
class NewsViewModel : ViewModel() {
    var newsList by mutableStateOf(listOf<NewsArticle>())
    var isLoading by mutableStateOf(true)
    var error by mutableStateOf<String?>(null)

    init { fetchNews() }

    fun fetchNews() {
        viewModelScope.launch {
            try {
                isLoading = true
                val response = RetrofitClient.apiService.getTopHeadlines()
                // Filtrar artículos eliminados por la API
                newsList = response.articles.filter { it.title != "[Removed]" }
                isLoading = false
            } catch (e: Exception) {
                error = "Error de conexión: Revisa tu internet"
                isLoading = false
            }
        }
    }
}

// --- 4. UI PRINCIPAL (T01Intro) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun T01Intro(navController: NavHostController) {
    val viewModel: NewsViewModel = viewModel()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Módulo 01: Perfil y Noticias") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Sección: Perfil Profesional (Requisito Académico)
            item { ProfessionalProfileCard() }

            item {
                Text(
                    text = "Noticias de Hoy",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Gestión de Estados (Carga, Error o Lista)
            if (viewModel.isLoading) {
                item {
                    Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (viewModel.error != null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(viewModel.error!!, modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            } else {
                items(viewModel.newsList) { article ->
                    NewsCard(article) {
                        // Codificación de parámetros para navegación segura
                        val title = URLEncoder.encode(article.title, StandardCharsets.UTF_8.toString())
                        val desc = URLEncoder.encode(article.description ?: "No hay descripción", StandardCharsets.UTF_8.toString())
                        val img = URLEncoder.encode(article.urlToImage ?: "none", StandardCharsets.UTF_8.toString())

                        navController.navigate("newsDetail/$title/$desc/$img")
                    }
                }
            }
        }
    }
}

// --- COMPONENTES DE APOYO ---

@Composable
fun ProfessionalProfileCard() {
    val darkBlue = Color(0xFF0D47A1)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = darkBlue),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = "https://ui-avatars.com/api/?name=Juan+Jose&background=fff&color=0D47A1&size=150",
                contentDescription = "Foto de perfil",
                modifier = Modifier.size(90.dp).clip(CircleShape).background(Color.White),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Juan José Cadavid", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
            Text("Estudiante de Ingeniería de Sistemas\nUniversidad Libre", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun NewsCard(article: NewsArticle, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            AsyncImage(
                model = article.urlToImage ?: "https://images.unsplash.com/photo-1504711434969-e33886168f5c?q=80&w=400",
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(160.dp),
                contentScale = ContentScale.Crop
            )
            Column(modifier = Modifier.padding(12.dp)) {
                Text(text = article.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
            }
        }
    }
}