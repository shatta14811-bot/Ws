package com.wusool.alhay

import android.app.Application

class App : Application() {

    lateinit var store: Store
    lateinit var db: AppDb
    lateinit var repo: Repo

    override fun onCreate() {
        super.onCreate()
        store = Store(this)
        db = AppDb.build(this, store.dbKey())
        repo = Repo(this)
    }
}
