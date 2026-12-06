package com.ultimatealarm.app

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ultimatealarm.app.core.Permissions
import com.ultimatealarm.app.ui.main.AlarmEditScreen
import com.ultimatealarm.app.ui.main.AlarmListScreen
import com.ultimatealarm.app.ui.main.MainViewModel
import com.ultimatealarm.app.ui.main.PermissionsScreen
import com.ultimatealarm.app.ui.stats.StatsScreen
import com.ultimatealarm.app.ui.theme.UltimateAlarmTheme
import com.ultimatealarm.domain.model.Alarm
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
        val onboarded = prefs.getBoolean(KEY_ONBOARDED, false)
        setContent {
            UltimateAlarmTheme {
                val nav = rememberNavController()
                val alarms by vm.alarms.collectAsStateWithLifecycle()
                NavHost(nav, startDestination = if (onboarded) "list" else "onboarding") {
                    composable("onboarding") {
                        PermissionsScreen(onBack = null, onDone = {
                            prefs.edit().putBoolean(KEY_ONBOARDED, true).apply()
                            nav.navigate("list") { popUpTo("onboarding") { inclusive = true } }
                        }, onTest = ::test)
                    }
                    composable("permissions") {
                        PermissionsScreen(onBack = { nav.popBackStack() }, onDone = { nav.popBackStack() }, onTest = ::test)
                    }
                    composable("list") {
                        val missing = Permissions.critical.filterNot { Permissions.isGranted(this@MainActivity, it) }.map { it.title }
                        AlarmListScreen(
                            alarms = alarms,
                            missingCritical = missing,
                            onAdd = { nav.navigate("edit/0") },
                            onEdit = { nav.navigate("edit/${it.id}") },
                            onToggle = vm::setEnabled,
                            onSkip = vm::skipNext,
                            onUnskip = vm::clearSkip,
                            onDelete = { vm.delete(it.id) },
                            onTest = ::test,
                            onPermissions = { nav.navigate("permissions") },
                            onStats = { nav.navigate("stats") },
                        )
                    }
                    composable("edit/{id}") { entry ->
                        val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                        EditRoute(id, onDone = { nav.popBackStack() })
                    }
                    composable("stats") { StatsScreen(onBack = { nav.popBackStack() }) }
                }
            }
        }
    }

    @Composable
    private fun EditRoute(
        id: Long,
        onDone: () -> Unit,
    ) {
        var loaded by remember { mutableStateOf(id == 0L) }
        var alarm by remember { mutableStateOf<Alarm?>(null) }
        LaunchedEffect(id) {
            if (id != 0L) {
                alarm = vm.load(id)
                loaded = true
            }
        }
        if (loaded) {
            AlarmEditScreen(initial = alarm, onSave = {
                vm.save(it)
                onDone()
            }, onBack = onDone)
        }
    }

    private fun test() {
        vm.testAlarm()
        Toast.makeText(this, getString(R.string.test_alarm_scheduled), Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val KEY_ONBOARDED = "onboarded"
    }
}
