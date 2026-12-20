package com.burixer85.minevera.core.di

import android.content.Context
import com.burixer85.minevera.core.sync.FirebaseKeys
import com.burixer85.minevera.core.sync.HouseholdService
import com.burixer85.minevera.core.sync.RemoteFridge
import com.burixer85.minevera.core.sync.SharedPhotos
import com.burixer85.minevera.core.sync.firestore.FirestoreHouseholdService
import com.burixer85.minevera.core.sync.firestore.FirestoreRemoteFridge
import com.burixer85.minevera.image.data.LocalImageStore
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SyncModule {

    @Binds
    abstract fun bindRemoteFridge(impl: FirestoreRemoteFridge): RemoteFridge

    @Binds
    abstract fun bindSharedPhotos(impl: LocalImageStore): SharedPhotos

    @Binds
    abstract fun bindHouseholdService(impl: FirestoreHouseholdService): HouseholdService

    companion object {
        @Provides
        @Singleton
        fun provideFirebaseKeys(): FirebaseKeys = FirebaseKeys.fromBuild()

        /** Only asked for once the keys are complete: the build carries no google-services.json. */
        @Provides
        @Singleton
        fun provideFirebaseApp(@ApplicationContext context: Context, keys: FirebaseKeys): FirebaseApp =
            FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApiKey(keys.apiKey)
                    .setApplicationId(keys.appId)
                    .setProjectId(keys.projectId)
                    .build(),
            )

        @Provides
        fun provideFirestore(app: FirebaseApp): FirebaseFirestore = FirebaseFirestore.getInstance(app)

        @Provides
        fun provideAuth(app: FirebaseApp): FirebaseAuth = FirebaseAuth.getInstance(app)
    }
}
