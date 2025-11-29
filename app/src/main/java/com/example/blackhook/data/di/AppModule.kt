package com.example.blackhook.data.di

import android.content.Context
import com.example.blackhook.data.model.SignatureRepository
import com.example.blackhook.data.model.XPrefsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideXPrefsRepository(@ApplicationContext context: Context): XPrefsRepository {
        return XPrefsRepository(context)
    }

    @Provides
    @Singleton
    fun provideSignatureRepository(
        @ApplicationContext context: Context,
        prefs: XPrefsRepository
    ): SignatureRepository {
        return SignatureRepository(context, prefs)
    }

}