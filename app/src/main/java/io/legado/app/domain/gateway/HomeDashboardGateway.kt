package io.legado.app.domain.gateway

import io.legado.app.domain.model.HomeDailyReadTime
import io.legado.app.domain.model.HomeDashboardSection
import io.legado.app.domain.model.HomeReadingBook
import kotlinx.coroutines.flow.Flow

interface HomeDashboardGateway {
    fun observeTotalReadBooks(): Flow<Int>

    fun observeTotalReadTime(): Flow<Long>

    fun observeReadTime(date: String): Flow<Long>

    /** 最近 [days] 天（含今天）逐日阅读时长，时间正序；无记录的日期补 0。 */
    fun observeWeeklyReadTime(days: Int): Flow<List<HomeDailyReadTime>>

    fun observeRecentBooks(limit: Int): Flow<List<HomeReadingBook>>

    fun observeDailyGoal(defaultValue: Int): Flow<Int>

    fun observeSelectedSourceSetUrl(): Flow<String?>

    fun observeVisibleSections(): Flow<Set<HomeDashboardSection>>

    suspend fun updateDailyGoal(minutes: Int)

    suspend fun updateSelectedSourceSetUrl(sourceUrl: String)

    suspend fun updateVisibleSections(sections: Set<HomeDashboardSection>)
}
