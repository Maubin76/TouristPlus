package com.touristplus.app.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Mise en forme des dates, heures, durées et distances, en français.
 */
object Formats {
	/** Espace fine insécable, avant les unités et entre les milliers. */
	const val kThinSpace = ' '

	/** Jour court : « sam. 12 avril ». */
	private val kShortDay = DateTimeFormatter.ofPattern("EEE d MMMM", Locale.FRENCH)

	/** Jour long : « samedi 12 avril 2027 ». */
	private val kLongDay = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH)

	/** Date compacte : « 12 avr. ». */
	private val kCompactDay = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)

	/**
	 * Jour court du jour [inEpochDay].
	 */
	fun shortDay(inEpochDay: Long): String = LocalDate.ofEpochDay(inEpochDay).format(kShortDay)

	/**
	 * Jour long du jour [inEpochDay], avec une majuscule.
	 */
	fun longDay(inEpochDay: Long): String = LocalDate.ofEpochDay(inEpochDay).format(kLongDay).replaceFirstChar { it.uppercase() }

	/**
	 * Période d'un voyage : « 12 avr. » ou « 12 avr. – 19 avr. 2027 ».
	 */
	fun period(inStartEpochDay: Long, inEndEpochDay: Long): String {
		val vStart = LocalDate.ofEpochDay(inStartEpochDay)
		val vEnd = LocalDate.ofEpochDay(inEndEpochDay)
		return if (inStartEpochDay == inEndEpochDay) {
			"${vStart.format(kCompactDay)} ${vStart.year}"
		} else {
			"${vStart.format(kCompactDay)} – ${vEnd.format(kCompactDay)} ${vEnd.year}"
		}
	}

	/**
	 * Heure [inMinutes] (minutes depuis minuit) : « 9 h 30 », « 14 h ».
	 */
	fun time(inMinutes: Int): String {
		val vHours = (inMinutes / 60) % 24
		val vMinutes = inMinutes % 60
		return if (vMinutes == 0) "$vHours${kThinSpace}h" else "$vHours${kThinSpace}h${kThinSpace}%02d".format(vMinutes)
	}

	/**
	 * Durée [inMinutes] : « 45 min », « 1 h », « 2 h 30 ».
	 */
	fun duration(inMinutes: Int): String {
		val vHours = inMinutes / 60
		val vMinutes = inMinutes % 60
		return when {
			vHours == 0 -> "$vMinutes${kThinSpace}min"
			vMinutes == 0 -> "$vHours${kThinSpace}h"
			else -> "$vHours${kThinSpace}h${kThinSpace}%02d".format(vMinutes)
		}
	}

	/**
	 * Distance [inMeters] : « 850 m », « 1,2 km ».
	 */
	fun distance(inMeters: Double): String = if (inMeters < 1000) {
		"${(inMeters / 10).toInt() * 10}${kThinSpace}m"
	} else {
		"%.1f".format(Locale.FRENCH, inMeters / 1000) + "${kThinSpace}km"
	}

	/**
	 * Taille de fichier [inBytes] : « 350 ko », « 1,4 Mo ».
	 */
	fun size(inBytes: Long): String = if (inBytes < 1_000_000) {
		"${(inBytes / 1000).coerceAtLeast(1)}${kThinSpace}ko"
	} else {
		"%.1f".format(Locale.FRENCH, inBytes / 1_000_000.0) + "${kThinSpace}Mo"
	}

	/** Jour de semaine abrégé : « Sam. ». */
	private val kWeekDay = DateTimeFormatter.ofPattern("EEE", Locale.FRENCH)

	/** Jour et mois : « 13 mars ». */
	private val kDayMonth = DateTimeFormatter.ofPattern("d MMMM", Locale.FRENCH)

	/** Mois et année : « août 2026 ». */
	private val kMonthYear = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH)

	/**
	 * Heure au format horaire des maquettes : « 09:30 », « 15:30 ».
	 */
	fun clock(inMinutes: Int): String = "%02d:%02d".format((inMinutes / 60) % 24, inMinutes % 60)

	/**
	 * Jour de semaine abrégé avec majuscule et point : « Sam. ».
	 */
	fun weekDay(inEpochDay: Long): String {
		val vDay = LocalDate.ofEpochDay(inEpochDay).format(kWeekDay).trimEnd('.')
		return vDay.replaceFirstChar { it.uppercase() } + "."
	}

	/**
	 * Jour et mois : « 13 mars ».
	 */
	fun dayMonth(inEpochDay: Long): String = LocalDate.ofEpochDay(inEpochDay).format(kDayMonth)

	/**
	 * Jour de semaine et date : « Ven. 12 mars ».
	 */
	fun weekDayMonth(inEpochDay: Long): String = weekDay(inEpochDay) + " " + dayMonth(inEpochDay)

	/**
	 * Puce de jour de la carte : « Sam. 13 ».
	 */
	fun weekDayNumber(inEpochDay: Long): String = weekDay(inEpochDay) + " " + LocalDate.ofEpochDay(inEpochDay).dayOfMonth

	/**
	 * Mois et année : « août 2026 ».
	 */
	fun monthYear(inEpochDay: Long): String = LocalDate.ofEpochDay(inEpochDay).format(kMonthYear)

	/**
	 * Période compacte des maquettes : « 5 avril », « 12–14 mars », « 30 mars – 2 avril », avec l'année si
	 * [inWithYear] (« 12–14 mars 2027 »).
	 */
	fun compactPeriod(inStartEpochDay: Long, inEndEpochDay: Long, inWithYear: Boolean = false): String {
		val vStart = LocalDate.ofEpochDay(inStartEpochDay)
		val vEnd = LocalDate.ofEpochDay(inEndEpochDay)
		val vText = when {
			inStartEpochDay == inEndEpochDay -> dayMonth(inStartEpochDay)
			vStart.month == vEnd.month && vStart.year == vEnd.year -> "${vStart.dayOfMonth}–${dayMonth(inEndEpochDay)}"
			else -> "${dayMonth(inStartEpochDay)} – ${dayMonth(inEndEpochDay)}"
		}
		return if (inWithYear) "$vText ${vEnd.year}" else vText
	}

	/**
	 * Durée d'un voyage : « 1 jour », « 3 jours, 2 nuits ».
	 */
	fun stay(inDays: Int): String = when {
		inDays <= 1 -> "1 jour"
		inDays == 2 -> "2 jours, 1 nuit"
		else -> "$inDays jours, ${inDays - 1} nuits"
	}
}
