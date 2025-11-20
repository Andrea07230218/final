package com.example.thelastone.di

import com.example.thelastone.data.repo.StartRepository
import com.example.thelastone.data.repo.impl.StartRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class StartModule {

    @Binds
    @Singleton
    abstract fun bindStartRepository(
        impl: StartRepositoryImpl
    ): StartRepository
}