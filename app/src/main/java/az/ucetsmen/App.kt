package az.ucetsmen

import android.app.Application
import az.ucetsmen.data.Repo

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
    }
}
