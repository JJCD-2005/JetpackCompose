package com.juan.myfirstcomposeapp

import com.juan.myfirstcomposeapp.News.NewsDetailScreen
import com.juan.myfirstcomposeapp.News.T01Intro
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.juan.myfirstcomposeapp.AdministradorTareas.T02TasksScreen
import com.juan.myfirstcomposeapp.AppFinanciera.T04FinanceScreen
import com.juan.myfirstcomposeapp.Clima.T03WeatherScreen
import com.juan.myfirstcomposeapp.RecetarioAI.T05AIScreen
import com.juan.myfirstcomposeapp.ui.theme.MyFirstComposeAppTheme

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Hub : Screen("hub", "Plan Maestro Unilibre", Icons.Default.Home)
    object T01 : Screen("t01", "Taller 1: Noticias", Icons.Default.Newspaper)
    object T02 : Screen("tareas", "Taller 2: Tareas", Icons.Default.TaskAlt)
    object T03 : Screen("clima", "Taller 3: Clima", Icons.Default.WbSunny)
    object T04 : Screen("finanzas", "Taller 4: Finanzas", Icons.Default.AccountBalanceWallet)
    object T05 : Screen("recetas", "Taller 5: Asistente IA", Icons.Default.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MyFirstComposeAppTheme {
                val navController = rememberNavController()
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    NavHost(navController = navController, startDestination = Screen.Hub.route) {
                        composable(Screen.Hub.route) { HubScreen(navController) }
                        composable(Screen.T01.route) { T01Intro(navController) }
                        composable(
                            route = "newsDetail/{title}/{desc}/{img}",
                            arguments = listOf(
                                navArgument("title") { type = NavType.StringType },
                                navArgument("desc") { type = NavType.StringType },
                                navArgument("img") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val title = backStackEntry.arguments?.getString("title") ?: ""
                            val desc = backStackEntry.arguments?.getString("desc") ?: ""
                            val img = backStackEntry.arguments?.getString("img") ?: ""
                            NewsDetailScreen(title, desc, img, navController)
                        }
                        composable(Screen.T02.route) { T02TasksScreen(navController) }
                        composable(Screen.T03.route) { T03WeatherScreen(navController) }
                        composable(Screen.T04.route) { T04FinanceScreen(navController) }
                        // Sincronizado con el nombre de la función en T05AI.kt
                        composable(Screen.T05.route) { T05AIScreen(navController) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(navController: NavHostController) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("MIS TALLERES UNILIBRE", fontWeight = FontWeight.ExtraBold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Bienvenido, Juan José", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            val modules = listOf(Screen.T01, Screen.T02, Screen.T03, Screen.T04, Screen.T05)
            modules.forEach { screen ->
                ElevatedCard(
                    onClick = { navController.navigate(screen.route) },
                    modifier = Modifier.fillMaxWidth().height(80.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp).fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = screen.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(20.dp))
                        Text(text = screen.title, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}