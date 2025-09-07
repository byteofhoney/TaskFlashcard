package com.task.flashcard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.task.flashcard.ui.theme.TaskFlashcardTheme

data class Flashcard(
    val id: String,
    val question: String,
    val answer: String
)

data class FlashcardSet(
    val id: String,
    val name: String,
    val cards: List<Flashcard>
)

class FlashcardViewModel : ViewModel() {

    private val _sets = mutableStateOf<List<FlashcardSet>>(emptyList())
    val sets: State<List<FlashcardSet>> = _sets

    private val _isPremium = mutableStateOf(false)
    val isPremium: State<Boolean> = _isPremium

    private val _darkMode = mutableStateOf(false)
    val darkMode: State<Boolean> = _darkMode

    private val _currentCards = mutableStateOf<List<Flashcard>>(emptyList())
    val currentCards: State<List<Flashcard>> = _currentCards

    fun createSet(name: String): String {
        val newId = System.currentTimeMillis().toString()
        val newSet = FlashcardSet(newId, name, emptyList())
        _sets.value = _sets.value + newSet
        _currentCards.value = emptyList()
        return newId
    }

    fun addCard(setId: String, question: String, answer: String) {
        val newCard = Flashcard(
            id = System.currentTimeMillis().toString(),
            question = question,
            answer = answer
        )
        _currentCards.value = _currentCards.value + newCard
    }

    fun finishSet(setId: String) {
        _sets.value = _sets.value.map { set ->
            if (set.id == setId) {
                set.copy(cards = _currentCards.value)
            } else set
        }
        _currentCards.value = emptyList()
    }

    fun togglePremium() {
        _isPremium.value = !_isPremium.value
        if (!_isPremium.value) {
            _darkMode.value = false
        }
    }

    fun toggleDarkMode() {
        if (_isPremium.value) {
            _darkMode.value = !_darkMode.value
        }
    }

    fun canCreateNewSet(): Boolean {
        return _isPremium.value || _sets.value.size < 1
    }

    fun getSet(setId: String): FlashcardSet? {
        return _sets.value.find { it.id == setId }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: FlashcardViewModel = viewModel()
            val darkMode by viewModel.darkMode

            TaskFlashcardTheme(darkTheme = darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FlashcardApp(viewModel)
                }
            }
        }
    }
}

@Composable
fun FlashcardApp(viewModel: FlashcardViewModel) {
    val navController = rememberNavController()

    FlashcardNavigation(
        navController = navController,
        viewModel = viewModel
    )
}

@Composable
fun FlashcardNavigation(
    navController: NavHostController,
    viewModel: FlashcardViewModel
) {
    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToAddCards = { setId ->
                    navController.navigate("addCards/$setId")
                },
                onNavigateToViewer = { setId ->
                    navController.navigate("viewer/$setId")
                },
                onNavigateToPremium = {
                    navController.navigate("premium")
                }
            )
        }
        composable("addCards/{setId}") { backStackEntry ->
            val setId = backStackEntry.arguments?.getString("setId") ?: ""
            AddCardsScreen(
                setId = setId,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable("viewer/{setId}") { backStackEntry ->
            val setId = backStackEntry.arguments?.getString("setId") ?: ""
            ViewerScreen(
                setId = setId,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable("premium") {
            PremiumScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: FlashcardViewModel,
    onNavigateToAddCards: (String) -> Unit,
    onNavigateToViewer: (String) -> Unit,
    onNavigateToPremium: () -> Unit
) {
    val sets by viewModel.sets
    val isPremium by viewModel.isPremium
    val darkMode by viewModel.darkMode
    var showNewSetDialog by remember { mutableStateOf(false) }
    var newSetName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Flash Cards") })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Simple New Card Set Button
            Button(
                onClick = { showNewSetDialog = true },
                enabled = viewModel.canCreateNewSet(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("New Card Set")
                if (!isPremium && sets.size >= 1) {
                    Text(" (Premium Only)")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Simple Card Sets List
            if (sets.isNotEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(sets) { set ->
                        Button(
                            onClick = { onNavigateToViewer(set.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${set.name} (${set.cards.size} cards)")
                        }
                    }
                }
            } else {
                // Simple empty state
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No card sets yet.\nClick 'New Card Set' to start!",
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Simple Settings
            Text("Subscription: ${if (isPremium) "Premium" else "Free"}")

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dark Mode")
                Switch(
                    checked = darkMode,
                    onCheckedChange = { viewModel.toggleDarkMode() },
                    enabled = isPremium
                )
            }

            if (!isPremium) {
                Text("  ", style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Simple Premium Button
            if (!isPremium) {
                Button(
                    onClick = onNavigateToPremium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Get Premium!")
                }
            } else {
                Button(
                    onClick = { viewModel.togglePremium() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Cancel Subscription")
                }
            }
        }
    }

    // Simple Dialog
    if (showNewSetDialog) {
        AlertDialog(
            onDismissRequest = { showNewSetDialog = false },
            title = { Text("Set Name:-") },
            text = {
                TextField(
                    value = newSetName,
                    onValueChange = { newSetName = it },
                    label = { Text("Name Here: ") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newSetName.isNotBlank()) {
                            val setId = viewModel.createSet(newSetName.trim())
                            onNavigateToAddCards(setId)
                            newSetName = ""
                        }
                        showNewSetDialog = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showNewSetDialog = false
                        newSetName = ""
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCardsScreen(
    setId: String,
    viewModel: FlashcardViewModel,
    onNavigateBack: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    val currentCards by viewModel.currentCards

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add Cards") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Simple text fields
            TextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("Question") },
                modifier = Modifier.fillMaxWidth()
            )

            TextField(
                value = answer,
                onValueChange = { answer = it },
                label = { Text("Answer") },
                modifier = Modifier.fillMaxWidth()
            )

            // Simple buttons
            Button(
                onClick = {
                    if (question.isNotBlank() && answer.isNotBlank()) {
                        viewModel.addCard(setId, question.trim(), answer.trim())
                        viewModel.finishSet(setId)
                        onNavigateBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = question.isNotBlank() && answer.isNotBlank()
            ) {
                Text("Save Card")
            }

            Button(
                onClick = {
                    if (question.isNotBlank() && answer.isNotBlank()) {
                        viewModel.addCard(setId, question.trim(), answer.trim())
                        question = ""
                        answer = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = question.isNotBlank() && answer.isNotBlank()
            ) {
                Text("Add Another")
            }

            Button(
                onClick = {
                    viewModel.finishSet(setId)
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Finish Set")
            }

            if (currentCards.isNotEmpty()) {
                Text("Cards added: ${currentCards.size}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    setId: String,
    viewModel: FlashcardViewModel,
    onNavigateBack: () -> Unit
) {
    val set = viewModel.getSet(setId)
    var currentCardIndex by remember { mutableStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Read Cards") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (set == null || set.cards.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Text("No cards yet!")
            }
        } else {
            val currentCard = set.cards[currentCardIndex]

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Simple card display
                Column(
                    modifier = Modifier.weight(2f),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text("Question:-")
                    Text(currentCard.question)

                    Text("Answer:-")
                    Text(currentCard.answer)
                }

                // Simple navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(46.dp)
                ) {
                    Button(
                        onClick = {
                            if (currentCardIndex > 0) {
                                currentCardIndex--
                            }
                        },
                        enabled = currentCardIndex > 0,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Previous")
                    }

                    Button(
                        onClick = {
                            if (currentCardIndex < set.cards.size - 1) {
                                currentCardIndex++
                            }
                        },
                        enabled = currentCardIndex < set.cards.size - 1,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next")
                    }
                }

                Text(
                    "Card ${currentCardIndex + 1} / ${set.cards.size}",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumScreen(
    viewModel: FlashcardViewModel,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Get Premium!") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Premium Features will be:-")
            Text("* Unlimited card sets")
            Text("* Dark mode")

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    viewModel.togglePremium()
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Monthly => Rs.300")
            }

            Button(
                onClick = {
                    viewModel.togglePremium()
                    onNavigateBack()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Yearly => Rs.5000")
            }
        }
    }
}