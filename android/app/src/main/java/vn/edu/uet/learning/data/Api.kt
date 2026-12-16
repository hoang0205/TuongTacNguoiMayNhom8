package vn.edu.uet.learning.data

import com.google.gson.Gson
import com.google.gson.JsonNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import okhttp3.Credentials
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.Response
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

interface LearningApi {
    @POST("register") suspend fun register(@Body input: RegisterRequest): Account
    @GET("me") suspend fun me(): Account
    @PATCH("me") suspend fun renameMe(@Body input: RenameInput): Account
    @PUT("me/password") suspend fun changePassword(@Body input: PasswordChangeInput)
    @GET("profiles") suspend fun profiles(): List<LearnerProfile>
    @GET("profiles/archived") suspend fun archivedProfiles(): List<LearnerProfile>
    @POST("profiles") suspend fun createProfile(@Body input: ProfileInput): LearnerProfile
    @PUT("profiles/{id}") suspend fun updateProfile(@Path("id") id: String, @Body input: ProfileInput): LearnerProfile
    @DELETE("profiles/{id}") suspend fun archiveProfile(@Path("id") id: String)
    @POST("profiles/{id}/restore") suspend fun restoreProfile(@Path("id") id: String): LearnerProfile
    @DELETE("profiles/{id}/purge") suspend fun purgeProfile(@Path("id") id: String)
    @GET("profiles/{id}/settings") suspend fun settings(@Path("id") id: String): ProfileSettings
    @PUT("profiles/{id}/settings") suspend fun saveSettings(@Path("id") id: String, @Body input: RequestBody): ProfileSettings
    @POST("profiles/{id}/settings/reset") suspend fun resetSettings(@Path("id") id: String, @Body input: ResetSettingsInput): ProfileSettings
    @GET("profiles/{id}/path-state")
    suspend fun pathState(@Path("id") id: String): Response<PathStateSnapshot>
    @PUT("profiles/{id}/path-state")
    suspend fun savePathState(@Path("id") id: String, @Body input: PathStateInput): PathStateSnapshot
    @POST("profiles/{id}/path-results")
    suspend fun postPathResults(@Path("id") id: String, @Body input: List<PathResultInput>): PathResultsReceipt
    @GET("profiles/{id}/path-summary")
    suspend fun pathSummary(
        @Path("id") id: String, @Query("scope") scope: PathSummaryScope, @Query("chapter") chapter: Int? = null
    ): PathSummary
    @GET("classes") suspend fun classes(): List<ClassSummary>
    @GET("classes/{id}/profiles") suspend fun classProfiles(@Path("id") id: Long): List<LearnerProfile>
    @GET("classes/{id}/overview") suspend fun classOverview(@Path("id") id: Long): ClassOverview
    @GET("lessons") suspend fun lessons(): List<Lesson>
    @GET("profiles/{id}/practice-lessons") suspend fun practiceLessons(@Path("id") id: String, @Query("authoring") authoring: Boolean = false): List<Lesson>
    @POST("profiles/{id}/practice-lessons")
    suspend fun createPracticeLesson(@Path("id") id: String, @Body input: PracticeLessonInput): Lesson
    @PUT("profiles/{id}/practice-lessons/{lessonId}")
    suspend fun updatePracticeLesson(
        @Path("id") id: String, @Path("lessonId") lessonId: String, @Body input: PracticeLessonUpdate
    ): Lesson
    @POST("profiles/{id}/practice-lessons/{lessonId}/assign")
    suspend fun assignPracticeLesson(
        @Path("id") id: String, @Path("lessonId") lessonId: String,
        @Query("reviewedVersion") reviewedVersion: Int? = null
    ): Lesson
    @GET("profiles/{id}/ai/advice")
    suspend fun weeklyAdvice(@Path("id") id: String): AiAdvice
    @POST("profiles/{id}/ai/practice-drafts")
    suspend fun generatePracticeDraft(@Path("id") id: String, @Body input: AiDraftRequest): Lesson
    @GET("profiles/{id}/progress") suspend fun progress(@Path("id") id: String): Progress
    @DELETE("profiles/{id}/progress") suspend fun resetProgress(@Path("id") id: String)
    @POST("profiles/{id}/submissions") suspend fun submit(@Path("id") id: String, @Body request: SubmitRequest): SubmitResult
}

private val gson = Gson()

internal suspend fun LearningApi.saveSettings(id: String, input: SettingsInput): ProfileSettings {
    val body = gson.toJsonTree(input).asJsonObject
    body.remove("resetVoice")
    if (input.resetVoice) body.add("voice", JsonNull.INSTANCE)
    return saveSettings(id, body.toString().toRequestBody("application/json".toMediaType()))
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
