package externius.rdmg.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import externius.rdmg.repository.JsonResourceRepository
import externius.rdmg.repository.JsonResourceRepositoryImpl
import externius.rdmg.repository.ThemeRepository
import externius.rdmg.repository.ThemeRepositoryImpl
import javax.inject.Singleton

@Suppress("unused")
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindThemeRepository(
        impl: ThemeRepositoryImpl,
    ): ThemeRepository

    @Binds
    @Singleton
    abstract fun bindJsonResourceRepository(
        impl: JsonResourceRepositoryImpl,
    ): JsonResourceRepository
}
