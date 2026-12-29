package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.example.data.local.AlMorakmeenDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class BaseMorakmeenWidgetProvider(private val sizeKey: String) : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { WidgetDataUpdater.updateSingleWidget(context, it, sizeKey) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            val dao = AlMorakmeenDatabase.getInstance(appContext).communityAdminDao()
            appWidgetIds.forEach { dao.deleteWidgetSetting(it) }
        }
    }
}

class SmallMorakmeenWidgetProvider : BaseMorakmeenWidgetProvider("SMALL")
class MediumMorakmeenWidgetProvider : BaseMorakmeenWidgetProvider("MEDIUM")
class LargeMorakmeenWidgetProvider : BaseMorakmeenWidgetProvider("LARGE")
