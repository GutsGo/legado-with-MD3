package io.legado.app.domain.model

data class HomeDashboard(
    val totalReadBooks: Int,
    val totalReadTimeMillis: Long,
    val todayReadTimeMillis: Long,
    val dailyGoalMinutes: Int,
    val recentBooks: List<HomeReadingBook>,
    /** 最近 N 天逐日阅读时长，按时间正序（最旧在前，含今天）。 */
    val weeklyReadTime: List<HomeDailyReadTime> = emptyList(),
)

/** 单日阅读时长；epochDay 用于界面还原日期，不携带时区/格式细节。 */
data class HomeDailyReadTime(
    val epochDay: Long,
    val readTimeMillis: Long,
)

data class HomeReadingBook(
    val bookUrl: String?,
    val name: String,
    val author: String,
    val origin: String?,
    val coverPath: String?,
    val chapterTitle: String?,
    val chapterProgress: Float?,
    val isPrivate: Boolean,
)

enum class HomeDashboardSection(val storageValue: String) {
    RecentBook("recent_book"),
    TotalReadBooks("total_read_books"),
    TotalReadTime("total_read_time"),
    RecentBooks("recent_books"),
    DailyGoal("daily_goal"),
    WeeklyReading("weekly_reading"),
    WebDavBackup("webdav_backup"),
    DimensionalBookshelf("dimensional_bookshelf");

    companion object {
        /** 写入前缀：带前缀说明配置已按当前区块全集序列化过。 */
        private const val STORAGE_VERSION_PREFIX = "v2:"

        fun fromStorage(value: String): Set<HomeDashboardSection> {
            if (value.isBlank()) return DEFAULT_HOME_DASHBOARD_SECTIONS
            val isCurrentFormat = value.startsWith(STORAGE_VERSION_PREFIX)
            val body = if (isCurrentFormat) {
                value.removePrefix(STORAGE_VERSION_PREFIX)
            } else {
                value
            }
            val sections = body
                .split(',')
                .map(String::trim)
                .mapNotNull { stored ->
                    entries.firstOrNull { it.storageValue == stored }
                }
                .toSet()
            if (sections.isEmpty()) return DEFAULT_HOME_DASHBOARD_SECTIONS
            // 旧格式早于「最近 7 天阅读」：迁移时补上，改写成 v2 前缀后用户关掉不会再被自动打开。
            return if (isCurrentFormat) sections else sections + WeeklyReading
        }

        fun toStorage(sections: Set<HomeDashboardSection>): String =
            STORAGE_VERSION_PREFIX + entries
                .filter(sections::contains)
                .joinToString(",") { it.storageValue }
    }
}

/** 未配置或存储为空时的默认区块；WebDav 备份与立体书架默认不在首页展示。 */
val DEFAULT_HOME_DASHBOARD_SECTIONS: Set<HomeDashboardSection> =
    HomeDashboardSection.entries.toSet() - HomeDashboardSection.WebDavBackup - HomeDashboardSection.DimensionalBookshelf

const val DEFAULT_DAILY_READING_GOAL_MINUTES = 30
const val MAX_DAILY_READING_GOAL_MINUTES = 24 * 60
