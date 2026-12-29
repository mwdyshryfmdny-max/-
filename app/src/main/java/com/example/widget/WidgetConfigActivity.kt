package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppContainer
import com.example.data.local.RoomEntity
import com.example.data.local.WidgetSettingsEntity
import com.example.ui.theme.AlMorakmeenTheme
import kotlinx.coroutines.launch

class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(RESULT_CANCELED)

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val container = AppContainer(applicationContext)
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)
        val sizeKey = when (info?.provider?.className) {
            SmallMorakmeenWidgetProvider::class.java.name -> "SMALL"
            MediumMorakmeenWidgetProvider::class.java.name -> "MEDIUM"
            else -> "LARGE"
        }

        setContent {
            AlMorakmeenTheme(darkTheme = true) {
                var userId by remember { mutableStateOf<String?>(null) }
                var rooms by remember { mutableStateOf<List<RoomEntity>>(emptyList()) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    val user = container.authRepository.restoreSessionUser()
                    userId = user?.id
                    if (user != null) {
                        rooms = container.database.authRoomDao().getRoomsForUserOnce(user.id)
                    }
                }

                Scaffold { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("اختر غرفة للويدجت", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            "يمكنك إضافة أكثر من ويدجت على الشاشة الرئيسية وعرض غرفة مختلفة في كل منها.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (userId == null || rooms.isEmpty()) {
                            Text(
                                if (userId == null) "سجّل الدخول داخل التطبيق أولاً ثم أضف الويدجت."
                                else "لا توجد غرف حالياً. أنشئ غرفة أو انضم لغرفة أولاً.",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Button(
                                onClick = { finish() },
                                modifier = Modifier.fillMaxWidth().testTag("widget_config_close"),
                            ) {
                                Text("إغلاق")
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(rooms, key = { it.id }) { room ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                scope.launch {
                                                    container.database.communityAdminDao().upsertWidgetSetting(
                                                        WidgetSettingsEntity(
                                                            appWidgetId = appWidgetId,
                                                            roomId = room.id,
                                                            userId = userId ?: return@launch,
                                                            widgetSize = sizeKey,
                                                        )
                                                    )
                                                    WidgetDataUpdater.updateSingleWidget(
                                                        applicationContext,
                                                        appWidgetId,
                                                        sizeKey,
                                                    )
                                                    val resultValue = Intent().putExtra(
                                                        AppWidgetManager.EXTRA_APPWIDGET_ID,
                                                        appWidgetId,
                                                    )
                                                    setResult(RESULT_OK, resultValue)
                                                    finish()
                                                }
                                            },
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        ),
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(room.name, style = MaterialTheme.typography.titleMedium)
                                            if (room.description.isNotBlank()) {
                                                Text(
                                                    room.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
