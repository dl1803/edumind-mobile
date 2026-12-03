package com.edumind.app.repository

import com.edumind.app.data.model.response.AppNotification
import com.edumind.app.data.model.response.NotificationPage
import com.edumind.app.data.model.response.NotificationTargetType
import com.edumind.app.data.model.response.NotificationType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeNotificationRepository @Inject constructor() : NotificationRepository {

    private var items: List<AppNotification> = buildSeed(System.currentTimeMillis())
    private val _unreadCount = MutableStateFlow(items.count { !it.isRead })
    override val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    override suspend fun refreshUnreadCount(): Result<Int> {
        delay(REFRESH_DELAY_MS)
        return Result.success(_unreadCount.value)
    }

    override suspend fun getNotifications(page: Int, pageSize: Int): Result<NotificationPage> {
        delay(LOAD_DELAY_MS)
        val safePage = page.coerceAtLeast(1)
        val from = (safePage - 1) * pageSize
        return Result.success(
            NotificationPage(
                items = items.drop(from).take(pageSize),
                page = safePage,
                hasMore = from + pageSize < items.size
            )
        )
    }

    override suspend fun markRead(id: String): Result<Unit> {
        delay(MUTATE_DELAY_MS)
        if (items.none { it.id == id }) {
            return Result.failure(NoSuchElementException("Không tìm thấy thông báo."))
        }
        items = items.map { if (it.id == id) it.copy(isRead = true) else it }
        publishUnreadCount()
        return Result.success(Unit)
    }

    override suspend fun markAllRead(): Result<Unit> {
        delay(MUTATE_DELAY_MS)
        items = items.map { it.copy(isRead = true) }
        publishUnreadCount()
        return Result.success(Unit)
    }

    private fun publishUnreadCount() {
        _unreadCount.value = items.count { !it.isRead }
    }

    private companion object {
        const val REFRESH_DELAY_MS = 200L
        const val LOAD_DELAY_MS = 700L
        const val MUTATE_DELAY_MS = 150L
        const val UNREAD_SEED_COUNT = 12
        const val MINUTE_MS = 60_000L
        const val HOUR_MS = 60 * MINUTE_MS
        const val DAY_MS = 24 * HOUR_MS

        fun buildSeed(nowMillis: Long): List<AppNotification> {
            val zone = ZoneId.systemDefault()
            val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
            fun today(minutesAgo: Long) = maxOf(startOfToday, nowMillis - minutesAgo * MINUTE_MS)
            fun yesterday(hoursBeforeMidnight: Long) = startOfToday - hoursBeforeMidnight * HOUR_MS
            fun earlier(daysAgo: Long) = startOfToday - daysAgo * DAY_MS - 3 * HOUR_MS

            val specs = listOf(
                Seed("Thanh toán thành công", "Bạn đã mua khóa học Python cho người mới bắt đầu. Bắt đầu học ngay!", NotificationType.PAYMENT, today(5), NotificationTargetType.PAYMENT, null),
                Seed("Khóa học mới: Lập trình Web với React", "Khóa học vừa được xuất bản. Khám phá bài học đầu tiên ngay hôm nay.", NotificationType.COURSE, today(40), NotificationTargetType.COURSE, "mock-course-01"),
                Seed("Nhắc nhở làm bài tập", "Bạn còn bài tập chương 2 chưa hoàn thành. Làm bài để ôn lại kiến thức vừa học.", NotificationType.EXERCISE, today(150), NotificationTargetType.LESSON, "mock-lesson-01"),
                Seed("Bảo trì hệ thống", "Hệ thống sẽ bảo trì từ 01:00 đến 03:00 sáng mai. Bạn có thể bị gián đoạn trong thời gian ngắn.", NotificationType.SYSTEM, yesterday(2), null, null),
                Seed("Bài giảng mới trong khóa Python cơ bản", "Giảng viên vừa thêm bài Biến và kiểu dữ liệu. Vào học ngay để không bỏ lỡ nội dung mới.", NotificationType.COURSE, yesterday(8), NotificationTargetType.LESSON, "mock-lesson-02"),
                Seed("Giao dịch đang chờ xử lý", "Giao dịch mua khóa học SQL nâng cao đang chờ xác nhận. Chúng tôi sẽ thông báo ngay khi hoàn tất.", NotificationType.PAYMENT, yesterday(14), NotificationTargetType.PAYMENT, null),
                Seed("Kết quả bài tập đã có", "Bạn đạt 8/10 điểm ở bài tập chương 1. Xem lại đáp án để cải thiện kết quả lần sau.", NotificationType.EXERCISE, earlier(2), NotificationTargetType.LESSON, "mock-lesson-01"),
                Seed("Cập nhật chính sách bảo mật", "Chúng tôi đã cập nhật điều khoản và chính sách bảo mật. Vui lòng xem lại nội dung mới.", NotificationType.SYSTEM, earlier(3), null, null),
                Seed("Khóa học bạn quan tâm đang giảm giá", "Ưu đãi giới hạn cho khóa học Cấu trúc dữ liệu và giải thuật. Nhanh tay đăng ký trước khi hết hạn.", NotificationType.COURSE, earlier(4), NotificationTargetType.COURSE, ""),
                Seed("Thanh toán thất bại", "Giao dịch mua khóa học Java cơ bản không thành công. Vui lòng thử lại hoặc chọn phương thức khác.", NotificationType.PAYMENT, earlier(5), NotificationTargetType.PAYMENT, null),
                Seed("Sắp hết hạn nộp bài", "Bài tập chương 3 sẽ đóng sau 2 ngày nữa. Hãy hoàn thành trước thời hạn.", NotificationType.EXERCISE, earlier(6), NotificationTargetType.LESSON, "mock-lesson-02"),
                Seed("Khóa học mới: Machine Learning căn bản", "Khóa học mới đã mở đăng ký. Tìm hiểu lộ trình học dành cho người mới bắt đầu.", NotificationType.COURSE, earlier(7), NotificationTargetType.COURSE, "mock-course-02"),
                Seed("Chào mừng bạn đến với EduMind", "Khám phá thư viện khóa học và trợ lý AI giúp bạn học hiệu quả hơn mỗi ngày.", NotificationType.SYSTEM, earlier(8), null, null),
                Seed("Khóa học bạn đã đăng ký có nội dung mới", "Chương 4 của khóa Lập trình Web với React đã được cập nhật video và tài liệu.", NotificationType.COURSE, earlier(9), NotificationTargetType.COURSE, "mock-course-01"),
                Seed("Hóa đơn điện tử đã sẵn sàng", "Hóa đơn cho khóa học Python cho người mới bắt đầu đã được gửi đến email của bạn.", NotificationType.PAYMENT, earlier(10), NotificationTargetType.PAYMENT, null),
                Seed("Bạn đã hoàn thành bài tập", "Chúc mừng! Bạn đã hoàn thành toàn bộ bài tập chương 2 với kết quả đạt yêu cầu.", NotificationType.EXERCISE, earlier(11), NotificationTargetType.LESSON, "mock-lesson-01"),
                Seed("Tính năng mới: Trợ lý AI trong bài giảng", "Bạn có thể đặt câu hỏi và nhận tóm tắt ngay trong trình phát video.", NotificationType.SYSTEM, earlier(12), null, null),
                Seed("Khóa học tiếp theo dành cho bạn", "Dựa trên tiến độ học, chúng tôi gợi ý khóa Cơ sở dữ liệu quan hệ cho bạn.", NotificationType.COURSE, earlier(13), NotificationTargetType.COURSE, "mock-course-02"),
                Seed("Thanh toán thành công", "Bạn đã mua khóa học Thiết kế giao diện với Figma.", NotificationType.PAYMENT, earlier(14), NotificationTargetType.PAYMENT, null),
                Seed("Đổi mật khẩu thành công", "Mật khẩu tài khoản của bạn vừa được thay đổi. Nếu không phải bạn, hãy liên hệ hỗ trợ.", NotificationType.SYSTEM, earlier(15), null, null)
            )
            return specs.mapIndexed { index, seed ->
                AppNotification(
                    id = "notification_%02d".format(index + 1),
                    title = seed.title,
                    body = seed.body,
                    type = seed.type,
                    isRead = index >= UNREAD_SEED_COUNT,
                    createdAtMillis = seed.createdAtMillis,
                    targetType = seed.targetType,
                    targetId = seed.targetId
                )
            }
        }
    }

    private class Seed(
        val title: String,
        val body: String,
        val type: NotificationType,
        val createdAtMillis: Long,
        val targetType: NotificationTargetType?,
        val targetId: String?
    )
}
