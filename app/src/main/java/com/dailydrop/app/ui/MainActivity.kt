package com.dailydrop.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.dailydrop.app.DailyDropApplication
import com.dailydrop.app.ui.theme.DailyDropTheme
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as DailyDropApplication

        lifecycleScope.launch {
            val userId = app.preferences.userId.firstOrNull()
            val isNewUser = userId == null

            setContent {
                DailyDropTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        if (isNewUser) {
                            OnboardingScreen(
                                onComplete = { displayName, groupAction ->
                                    handleOnboarding(displayName, groupAction)
                                }
                            )
                        } else {
                            // Handle deep link if present
                            intent?.data?.let { uri ->
                                if (uri.scheme == "dailydrop" && uri.host == "join") {
                                    val inviteCode = uri.lastPathSegment
                                    inviteCode?.let {
                                        DeepLinkScreen(inviteCode) { success ->
                                            if (success) {
                                                finish()
                                            }
                                        }
                                    }
                                }
                            } ?: run {
                                DashboardScreen()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun handleOnboarding(displayName: String, groupAction: GroupAction) {
        val app = application as DailyDropApplication

        lifecycleScope.launch {
            try {
                android.util.Log.d("MainActivity", "Starting onboarding for: $displayName")
                app.repository.saveUser(displayName)
                android.util.Log.d("MainActivity", "User saved successfully")

                when (groupAction) {
                    is GroupAction.Create -> {
                        android.util.Log.d("MainActivity", "Creating group...")
                        val inviteCode = app.repository.createGroup()
                        android.util.Log.d("MainActivity", "Group created with code: $inviteCode")
                        shareInviteCode(inviteCode)
                    }
                    is GroupAction.Join -> {
                        android.util.Log.d("MainActivity", "Joining group: ${groupAction.inviteCode}")
                        app.repository.joinGroup(groupAction.inviteCode)
                    }
                }

                android.util.Log.d("MainActivity", "Onboarding complete, finishing activity")
                finish()
            } catch (e: Exception) {
                android.util.Log.e("MainActivity", "Error during onboarding", e)
                e.printStackTrace()
            }
        }
    }

    private fun shareInviteCode(inviteCode: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "Join my Daily Drop group: dailydrop://join/$inviteCode")
        }
        startActivity(Intent.createChooser(shareIntent, "Share invite code"))
    }
}

sealed class GroupAction {
    object Create : GroupAction()
    data class Join(val inviteCode: String) : GroupAction()
}

@Composable
fun OnboardingScreen(onComplete: (String, GroupAction) -> Unit) {
    var displayName by remember { mutableStateOf("") }
    var showGroupChoice by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var inviteCode by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Welcome to Daily Drop",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (!showGroupChoice) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Display Name") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { showGroupChoice = true },
                enabled = displayName.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Continue")
            }
        } else {
            Text(
                text = "Choose an option",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { onComplete(displayName, GroupAction.Create) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Create New Group")
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showJoinDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Join Existing Group")
            }
        }

        if (showJoinDialog) {
            AlertDialog(
                onDismissRequest = { showJoinDialog = false },
                title = { Text("Join Group") },
                text = {
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it },
                        label = { Text("Invite Code") }
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onComplete(displayName, GroupAction.Join(inviteCode))
                        },
                        enabled = inviteCode.isNotBlank()
                    ) {
                        Text("Join")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showJoinDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun DeepLinkScreen(inviteCode: String, onResult: (Boolean) -> Unit) {
    LaunchedEffect(Unit) {
        // Handle joining via deep link
        onResult(true)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
fun DashboardScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Daily Drop",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Add the widget to your home screen to start tracking!",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
