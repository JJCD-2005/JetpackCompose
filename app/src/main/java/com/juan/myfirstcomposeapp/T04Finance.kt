package com.juan.myfirstcomposeapp

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import androidx.room.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// --- 1. BASE DE DATOS ---
@Entity(tableName = "transacciones")
data class TransaccionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val concepto: String,
    val monto: Double,
    val esIngreso: Boolean
)

@Dao
interface TransaccionDao {
    @Query("SELECT * FROM transacciones ORDER BY id DESC")
    suspend fun getAll(): List<TransaccionEntity>
    @Insert
    suspend fun insert(transaccion: TransaccionEntity)
    @Delete
    suspend fun delete(transaccion: TransaccionEntity)
}

@Database(entities = [TransaccionEntity::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transaccionDao(): TransaccionDao
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java, "finanzas_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// --- 2. VIEWMODEL ---
class FinanceViewModel(private val dao: TransaccionDao) : ViewModel() {
    private val _transacciones = MutableStateFlow<List<TransaccionEntity>>(emptyList())
    val transacciones = _transacciones.asStateFlow()

    var totalIngresos by mutableStateOf(0.0)
    var totalGastos by mutableStateOf(0.0)
    var balance by mutableStateOf(0.0)

    init { refrescarLista() }

    fun refrescarLista() {
        viewModelScope.launch(Dispatchers.IO) {
            val lista = dao.getAll()
            withContext(Dispatchers.Main) {
                _transacciones.value = lista
                totalIngresos = lista.filter { it.esIngreso }.sumOf { it.monto }
                totalGastos = lista.filter { !it.esIngreso }.sumOf { it.monto }
                balance = totalIngresos - totalGastos
            }
        }
    }

    fun agregarTransaccion(concepto: String, monto: Double, esIngreso: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insert(TransaccionEntity(concepto = concepto, monto = monto, esIngreso = esIngreso))
            refrescarLista()
        }
    }

    fun borrarTransaccion(transaccion: TransaccionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(transaccion)
            refrescarLista()
        }
    }
}

// --- 3. UI ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun T04FinanceScreen(navController: NavHostController) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.getDatabase(context).transaccionDao() }
    val viewModel = remember { FinanceViewModel(dao) }
    val lista by viewModel.transacciones.collectAsState()

    var concepto by remember { mutableStateOf("") }
    var monto by remember { mutableStateOf("") }
    var esIngresoSelected by remember { mutableStateOf(true) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Control de Finanzas") }) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize().padding(16.dp)) {

            // Gráfico
            ResumenCard(viewModel.totalIngresos, viewModel.totalGastos, viewModel.balance)

            Spacer(modifier = Modifier.height(16.dp))

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(value = concepto, onValueChange = { concepto = it }, label = { Text("Concepto") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = monto, onValueChange = { monto = it }, label = { Text("Monto") }, modifier = Modifier.fillMaxWidth())

                    Row(modifier = Modifier.padding(vertical = 8.dp)) {
                        FilterChip(selected = esIngresoSelected, onClick = { esIngresoSelected = true }, label = { Text("Ingreso") })
                        Spacer(modifier = Modifier.width(8.dp))
                        FilterChip(selected = !esIngresoSelected, onClick = { esIngresoSelected = false }, label = { Text("Gasto") })
                    }

                    Button(
                        onClick = {
                            val vMonto = monto.replace(",", ".").toDoubleOrNull()
                            if (concepto.isNotBlank() && vMonto != null && vMonto > 0) {
                                viewModel.agregarTransaccion(concepto, vMonto, esIngresoSelected)
                                concepto = ""; monto = ""
                                Toast.makeText(context, "Guardado correctamente", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Datos inválidos", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("REGISTRAR MOVIMIENTO")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(lista) { item ->
                    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (item.esIngreso) Icons.Default.TrendingUp else Icons.Default.TrendingDown, null, tint = if (item.esIngreso) Color(0xFF2E7D32) else Color.Red)
                            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(item.concepto, fontWeight = FontWeight.Bold)
                                Text("$${item.monto}", color = if (item.esIngreso) Color(0xFF2E7D32) else Color.Red)
                            }
                            IconButton(onClick = { viewModel.borrarTransaccion(item) }) {
                                Icon(Icons.Default.Delete, null, tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ResumenCard(ingresos: Double, gastos: Double, balance: Double) {
    val total = ingresos + gastos
    val porcentaje = if (total > 0) (ingresos / total).toFloat() else 0.5f
    val animPorcentaje by animateFloatAsState(targetValue = porcentaje)

    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(4.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Balance General", fontSize = 12.sp)
            Text("$${String.format("%.2f", balance)}", fontSize = 28.sp, fontWeight = FontWeight.Black, color = if (balance >= 0) Color(0xFF2E7D32) else Color.Red)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)).background(Color.Red.copy(0.2f))) {
                Box(modifier = Modifier.fillMaxWidth(animPorcentaje).fillMaxHeight().background(Color(0xFF4CAF50)))
            }
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Ingresos: $ingresos", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                Text("Gastos: $gastos", color = Color.Red, fontWeight = FontWeight.Bold)
            }
        }
    }
}