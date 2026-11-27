package io.legado.app.data.entities.readRecord

/** 按日期聚合的单日阅读时长（Room 查询结果 POJO），date 为 ISO yyyy-MM-dd。 */
data class ReadRecordDailyTime(
    val date: String,
    val readTime: Long,
)
