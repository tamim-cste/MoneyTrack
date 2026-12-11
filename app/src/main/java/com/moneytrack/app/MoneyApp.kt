package com.moneytrack.app

import android.app.Application
import android.content.Context
import com.moneytrack.app.data.AppDatabase
import com.moneytrack.app.data.Repository
import com.moneytrack.app.data.SettingsStore
import com.moneytrack.app.notify.BudgetNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Tiny hand-written DI container. Swap for Hilt later if the app grows. */
class AppContainer(ctx: Context) {
    val settings = SettingsStore(ctx)
    val notifier = BudgetNotifier(ctx)
    val repo = Repository(AppDatabase.build(ctx), settings, notifier)
}

class MoneyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CoroutineScope(Dispatchers.IO).launch { container.repo.seedIfEmpty() }
    }
}
