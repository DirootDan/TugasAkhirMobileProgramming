package com.restoran.pesanan

import android.app.Application
import com.restoran.pesanan.data.auth.AuthStore
import com.restoran.pesanan.data.remote.ApiClientFactory
import com.restoran.pesanan.data.repository.RestoranRepository

class RestoranApp : Application() {
    lateinit var authStore: AuthStore
        private set
    lateinit var repository: RestoranRepository
        private set

    override fun onCreate() {
        super.onCreate()
        authStore = AuthStore()
        val apiClientFactory = ApiClientFactory(authStore)
        repository = RestoranRepository(apiClientFactory)
    }
}
