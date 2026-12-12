package com.edumind.app.repository

import com.edumind.app.data.model.request.SubmitExerciseRequest
import com.edumind.app.data.model.response.ExerciseDto
import com.edumind.app.data.model.response.ExerciseEntry
import com.edumind.app.data.model.response.ExerciseResultDto
import com.edumind.app.data.remote.api.ExerciseApiService
import com.edumind.app.data.remote.api.LessonApiService
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.NetworkException
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteExerciseRepository @Inject constructor(
    private val exerciseApiService: ExerciseApiService,
    private val lessonApiService: LessonApiService
) : ExerciseRepository {

    override suspend fun getLessonExercise(lessonId: String): Result<ExerciseEntry?> {
        val lesson = execute("Không thể tải thông tin bài giảng.") {
            lessonApiService.getLessonDetail(lessonId)
        }.getOrElse { return Result.failure(it) }
        val exerciseId = lesson.exerciseId?.takeIf { it.isNotBlank() }
            ?: return Result.success(null)
        return getExercise(exerciseId).map { exercise ->
            ExerciseEntry(
                exerciseId = exercise.id.ifBlank { exerciseId },
                title = exercise.title,
                questionCount = exercise.questions.size
            )
        }
    }

    override suspend fun getExercise(exerciseId: String): Result<ExerciseDto> {
        return execute("Không thể tải bài tập.") { exerciseApiService.getExercise(exerciseId) }
    }

    override suspend fun submitExercise(
        exerciseId: String,
        request: SubmitExerciseRequest
    ): Result<ExerciseResultDto> {
        return execute("Không thể nộp bài.") { exerciseApiService.submitExercise(exerciseId, request) }
    }

    private suspend fun <T> execute(
        defaultMessage: String,
        call: suspend () -> Response<T>
    ): Result<T> {
        return try {
            val response = call()
            val body = response.body()
            when {
                response.isSuccessful && body != null -> Result.success(body)
                response.isSuccessful -> Result.failure(Exception(defaultMessage))
                else -> Result.failure(ApiErrorParser.parseError(response.code(), response.errorBody()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(NetworkException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
