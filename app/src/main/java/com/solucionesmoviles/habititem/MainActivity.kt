package com.solucionesmoviles.habititem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import java.time.LocalDate

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Create : Screen("create")
    object Detail : Screen("detail/{id}") {
        fun createRoute(id: Int) = "detail/$id"
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val db = Room.databaseBuilder(
            applicationContext,
            HabitDatabase::class.java, "habit-database"
        ).fallbackToDestructiveMigration().build()
        val dao = db.habitDao()

        setContent {
            MaterialTheme {
                AppNavigation(dao)
            }
        }
    }
}

@Composable
fun AppNavigation(dao: HabitDao) {
    val navController = rememberNavController()
    val viewModel: HabitViewModel = viewModel(factory = HabitViewModelFactory(dao))

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HabitTrackerApp(navController, viewModel)
        }
        composable(Screen.Create.route) {
            CreateHabitScreen(navController, viewModel)
        }
        composable(Screen.Detail.route) { backStackEntry ->
            val habitId = backStackEntry.arguments?.getString("id")
            DetailScreen(navController, habitId, viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitTrackerApp(navController: NavController, viewModel: HabitViewModel) {
    var selectedFilter by remember { mutableStateOf("Todos") }
    val todayDateString = LocalDate.now().toString()
    val habits by viewModel.habits.collectAsState()

    val completedCount = habits.count { it.isCompletedToday(todayDateString) }
    val progress = if (habits.isNotEmpty()) {
        completedCount.toFloat() / habits.size
    } else 0f

    val filteredHabits = habits.filter { habit ->
        when (selectedFilter) {
            "Completados" -> habit.isCompletedToday(todayDateString)
            "Pendientes" -> !habit.isCompletedToday(todayDateString)
            else -> true
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate(Screen.Create.route) }) {
                Icon(Icons.Filled.Add, contentDescription = "Crear hábito")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(text = "Panel de Hábitos", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(16.dp))

            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Progreso diario: ${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                FilterChip(
                    selected = selectedFilter == "Todos",
                    onClick = { selectedFilter = "Todos" },
                    label = { Text("Todos") }
                )
                FilterChip(
                    selected = selectedFilter == "Pendientes",
                    onClick = { selectedFilter = "Pendientes" },
                    label = { Text("Pendientes") }
                )
                FilterChip(
                    selected = selectedFilter == "Completados",
                    onClick = { selectedFilter = "Completados" },
                    label = { Text("Completados") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn {
                items(filteredHabits, key = { it.id }) { habit ->
                    HabitItem(
                        habit = habit,
                        todayString = todayDateString,
                        onToggle = { checked -> viewModel.toggleHabit(habit, checked) },
                        onDelete = { viewModel.deleteHabit(habit) },
                        onItemClick = { navController.navigate(Screen.Detail.createRoute(habit.id)) }
                    )
                }
            }
        }
    }
}

@Composable
fun HabitItem(
    habit: Habit,
    todayString: String,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onItemClick: () -> Unit
) {
    val isCompleted = habit.isCompletedToday(todayString)
    val streak = habit.calculateStreak(LocalDate.now())

    val backgroundColor = if (isCompleted) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable { onItemClick() },
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = isCompleted, onCheckedChange = onToggle)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (habit.description.isNotBlank()) {
                        Text(
                            text = habit.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Racha actual: $streak | Meta: ${habit.weeklyGoal}/sem",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Eliminar",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateHabitScreen(navController: NavController, viewModel: HabitViewModel) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var weeklyGoal by remember { mutableFloatStateOf(7f) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurar Nuevo Hábito") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Nombre del hábito") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripción o motivación (opcional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Meta semanal: ${weeklyGoal.toInt()} días",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = weeklyGoal,
                onValueChange = { weeklyGoal = it },
                valueRange = 1f..7f,
                steps = 5
            )
            Spacer(modifier = Modifier.weight(1f))
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addHabit(title, description, weeklyGoal.toInt())
                        navController.popBackStack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = title.isNotBlank()
            ) {
                Text("Guardar Hábito")
            }
        }
    }
}

@Composable
fun DetailScreen(navController: NavController, habitId: String?, viewModel: HabitViewModel) {
    val habits by viewModel.habits.collectAsState()
    val habit = habits.find { it.id.toString() == habitId }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = habit?.title ?: "Detalle", style = MaterialTheme.typography.headlineMedium)
        if (habit?.description?.isNotBlank() == true) {
            Text(
                text = habit.description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(24.dp))

        Text(text = "Registro histórico", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(16.dp))

        if (habit?.completedDates?.isEmpty() == true) {
            Text("No hay registros disponibles.", color = MaterialTheme.colorScheme.outline)
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(habit?.completedDates ?: emptyList()) { date ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = date, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = { navController.popBackStack() }, modifier = Modifier.fillMaxWidth()) {
            Text("Volver")
        }
    }
}