package com.natiopia.queue.barber.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.natiopia.queue.core.data.AppointmentRepository
import com.natiopia.queue.core.data.BlockedTimeRepository
import com.natiopia.queue.core.data.QueueRepository
import com.natiopia.queue.core.data.ShopRepository
import com.natiopia.queue.barber.BuildConfig
import com.natiopia.queue.core.data.StyleRepository
import com.natiopia.queue.core.maps.TomTomApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FirebaseModule {
    @Provides @Singleton fun auth(): FirebaseAuth = FirebaseAuth.getInstance()
    @Provides @Singleton fun firestore(): FirebaseFirestore = FirebaseFirestore.getInstance()
    @Provides @Singleton fun shopRepository(db: FirebaseFirestore): ShopRepository = ShopRepository(db)
    @Provides @Singleton fun blockedTimeRepository(db: FirebaseFirestore): BlockedTimeRepository = BlockedTimeRepository(db)
    @Provides @Singleton fun appointmentRepository(db: FirebaseFirestore): AppointmentRepository = AppointmentRepository(db)
    @Provides @Singleton fun queueRepository(db: FirebaseFirestore): QueueRepository = QueueRepository(db)
    @Provides @Singleton fun tomTomApi(): TomTomApi = TomTomApi(BuildConfig.TOMTOM_API_KEY)
    @Provides @Singleton fun styleRepository(db: FirebaseFirestore): StyleRepository = StyleRepository(db)
}
