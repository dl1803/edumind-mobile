package com.edumind.app.repository

import com.edumind.app.data.model.response.ContinueLearningItem
import com.edumind.app.data.model.response.CourseSummary
import com.edumind.app.data.model.response.FeaturedCourse
import com.edumind.app.data.model.response.toDomain
import com.edumind.app.data.remote.api.CourseApiService
import com.edumind.app.data.remote.api.ProgressApiService
import com.edumind.app.util.ApiErrorParser
import com.edumind.app.util.NetworkException
import kotlinx.coroutines.CancellationException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HomeRepositoryImpl @Inject constructor(
    private val courseApiService: CourseApiService,
    private val courseRepository: CourseRepository,
    private val progressApiService: ProgressApiService
) : HomeRepository {

    override suspend fun getFeaturedCourses(): Result<List<FeaturedCourse>> {
        return try {
            val response = courseApiService.getFeaturedCourses()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body.mapIndexed { index, dto -> dto.toDomain(rank = index) })
            } else {
                Result.failure(ApiErrorParser.parseError(response.code(), response.errorBody()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(NetworkException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getContinueLearningItems(): Result<List<ContinueLearningItem>> {
        return try {
            val response = progressApiService.getContinueLearning()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                Result.success(body.data.map { it.toDomain() })
            } else {
                Result.failure(ApiErrorParser.parseError(response.code(), response.errorBody()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(NetworkException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getRecommendedCourses(): Result<List<CourseSummary>> {
        return courseRepository
            .getCourses(pageSize = SECTION_PAGE_SIZE, sortBy = "recommended")
            .map { it.data }
    }

    override suspend fun getNewCourses(page: Int): Result<List<CourseSummary>> {
        return courseRepository
            .getCourses(page = page, pageSize = SECTION_PAGE_SIZE, sortBy = "newest")
            .map { it.data }
    }

    private companion object {
        const val SECTION_PAGE_SIZE = 8
    }
}
