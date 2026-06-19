package com.assetguard.app.data

import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET

interface RemoteAssetService {
    @GET("posts")
    suspend fun fetchManagementUpdates(): List<RemotePost>

    companion object {
        fun create(): RemoteAssetService =
            Retrofit.Builder()
                .baseUrl("https://jsonplaceholder.typicode.com/")
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(RemoteAssetService::class.java)
    }
}
