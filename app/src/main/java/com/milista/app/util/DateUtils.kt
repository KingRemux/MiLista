package com.milista.app.util

import com.milista.app.model.HistoryBar
import com.milista.app.model.HistoryPeriod
import com.milista.app.model.NoteSummary
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Utilidades de fechas y agrupación de totales por día, semana y mes.
 */
object DateUtils {

    private val spanishLocale = Locale("es", "AR")

    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy · HH:mm", spanishLocale)
        return sdf.format(Date(timestamp))
    }

    fun formatShortDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", spanishLocale)
        return sdf.format(Date(timestamp))
    }

    fun defaultNoteTitle(timestamp: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("dd/MM", spanishLocale)
        return "Compra ${sdf.format(Date(timestamp))}"
    }

    /**
     * Construye las barras del gráfico de totales según el período seleccionado.
     * - DAY: últimos 7 días
     * - WEEK: últimas 6 semanas
     * - MONTH: últimos 6 meses
     */
    fun buildHistoryBars(notes: List<NoteSummary>, period: HistoryPeriod): List<HistoryBar> {
        val now = Calendar.getInstance()
        return when (period) {
            HistoryPeriod.DAY -> {
                val labelFmt = SimpleDateFormat("EEE", spanishLocale)
                val detailFmt = SimpleDateFormat("dd/MM/yyyy", spanishLocale)
                (6 downTo 0).map { daysAgo ->
                    val cal = (now.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, -daysAgo)
                        setToStartOfDay()
                    }
                    val start = cal.timeInMillis
                    val end = (cal.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, 1)
                    }.timeInMillis
                    val bucket = notes.filter { it.createdAt in start until end }
                    HistoryBar(
                        label = labelFmt.format(Date(start)).replace(".", "").take(3)
                            .replaceFirstChar { it.uppercase(spanishLocale) },
                        detailLabel = detailFmt.format(Date(start)),
                        total = bucket.sumOf { it.total },
                        noteCount = bucket.size
                    )
                }
            }

            HistoryPeriod.WEEK -> {
                val detailFmt = SimpleDateFormat("dd/MM", spanishLocale)
                (5 downTo 0).map { weeksAgo ->
                    val cal = (now.clone() as Calendar).apply {
                        firstDayOfWeek = Calendar.MONDAY
                        set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                        add(Calendar.WEEK_OF_YEAR, -weeksAgo)
                        setToStartOfDay()
                    }
                    val start = cal.timeInMillis
                    val endCal = (cal.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, 7)
                    }
                    val end = endCal.timeInMillis
                    val lastDay = end - 1
                    val bucket = notes.filter { it.createdAt in start until end }
                    HistoryBar(
                        label = "S${cal.get(Calendar.WEEK_OF_YEAR)}",
                        detailLabel = "${detailFmt.format(Date(start))} - ${detailFmt.format(Date(lastDay))}",
                        total = bucket.sumOf { it.total },
                        noteCount = bucket.size
                    )
                }
            }

            HistoryPeriod.MONTH -> {
                val labelFmt = SimpleDateFormat("MMM", spanishLocale)
                val detailFmt = SimpleDateFormat("MMMM yyyy", spanishLocale)
                (5 downTo 0).map { monthsAgo ->
                    val cal = (now.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        add(Calendar.MONTH, -monthsAgo)
                        setToStartOfDay()
                    }
                    val start = cal.timeInMillis
                    val end = (cal.clone() as Calendar).apply {
                        add(Calendar.MONTH, 1)
                    }.timeInMillis
                    val bucket = notes.filter { it.createdAt in start until end }
                    HistoryBar(
                        label = labelFmt.format(Date(start)).replace(".", "").take(3)
                            .replaceFirstChar { it.uppercase(spanishLocale) },
                        detailLabel = detailFmt.format(Date(start))
                            .replaceFirstChar { it.uppercase(spanishLocale) },
                        total = bucket.sumOf { it.total },
                        noteCount = bucket.size
                    )
                }
            }
        }
    }

    private fun Calendar.setToStartOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
