package com.dezignpool.crm.di

import android.content.Context
import androidx.room.Room
import com.dezignpool.crm.data.local.database.*
import com.dezignpool.crm.data.remote.api.MetaApiService
import com.dezignpool.crm.data.remote.api.WhatsAppApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideLeadDao(db: AppDatabase): LeadDao = db.leadDao()
    @Provides fun provideActivityDao(db: AppDatabase): ActivityDao = db.activityDao()
    @Provides fun provideFollowUpDao(db: AppDatabase): FollowUpDao = db.followUpDao()
    @Provides fun provideTemplateDao(db: AppDatabase): WhatsAppTemplateDao = db.whatsAppTemplateDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    @Provides
    @Singleton
    @Named("meta")
    fun provideMetaRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://graph.facebook.com/v18.0/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    @Named("whatsapp")
    fun provideWhatsAppRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://graph.facebook.com/v18.0/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideMetaApiService(@Named("meta") retrofit: Retrofit): MetaApiService =
        retrofit.create(MetaApiService::class.java)

    @Provides
    @Singleton
    fun provideWhatsAppApiService(@Named("whatsapp") retrofit: Retrofit): WhatsAppApiService =
        retrofit.create(WhatsAppApiService::class.java)
}
