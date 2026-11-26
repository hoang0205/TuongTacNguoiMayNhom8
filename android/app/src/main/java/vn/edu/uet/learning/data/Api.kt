package vn.edu.uet.learning.data

import java.util.concurrent.TimeUnit
import okhttp3.Credentials
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

interface LearningApi {
    @POST("register") suspend fun register(@Body input: RegisterRequest): Account
    @GET("me") suspend fun me(): Account
    @GET("profiles") suspend fun profiles(): List<LearnerProfile>
    @POST("profiles") suspend fun createProfile(@Body input: ProfileInput): LearnerProfile
    @PUT("profiles/{id}") suspend fun updateProfile(@Path("id") id: String, @Body input: ProfileInput): LearnerProfile
    @DELETE("profiles/{id}") suspend fun archiveProfile(@Path("id") id: String)
    @GET("profiles/{id}/settings") suspend fun settings(@Path("id") id: String): ProfileSettings
    @PUT("profiles/{id}/settings") suspend fun saveSettings(@Path("id") id: String, @Body input: SettingsInput): ProfileSettings
    @GET("classes") suspend fun classes(): List<ClassSummary>
    @GET("classes/{id}/profiles") suspend fun classProfiles(@Path("id") id: Long): List<LearnerProfile>
    @GET("classes/{id}/overview") suspend fun classOverview(@Path("id") id: Long): ClassOverview
    @GET("lessons") suspend fun lessons(): List<Lesson>
    @GET("profiles/{id}/progress") suspend fun progress(@Path("id") id: String): Progress
    @POST("profiles/{id}/submissions") suspend fun submit(@Path("id") id: String, @Body request: SubmitRequest): SubmitResult
}

object ApiFactory {
    fun createPublic(baseUrl: String): LearningApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder().baseUrl(baseUrl.trim().trimEnd('/') + "/")
            .client(client).addConverterFactory(GsonConverterFactory.create()).build().create(LearningApi::class.java)
    }
    fun create(baseUrl: String, username: String, password: String): LearningApi {
        val credential = Credentials.basic(username, password)
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("Authorization", credential).build()) }
            .build()
        return Retrofit.Builder().baseUrl(baseUrl.trim().trimEnd('/') + "/")
            .client(client).addConverterFactory(GsonConverterFactory.create()).build().create(LearningApi::class.java)
    }
}
