package com.touristplus.app

import com.touristplus.app.domain.Formats
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Tests de la mise en forme des heures, durées, distances et dates.
 */
class FormatsTest {
	/** Espace fine insécable. */
	private val kS = Formats.kThinSpace

	/** Heures avec et sans minutes. */
	@Test
	fun time() {
		assertEquals("9${kS}h${kS}05", Formats.time(9 * 60 + 5))
		assertEquals("14${kS}h", Formats.time(14 * 60))
	}

	/** Durées en minutes, en heures, et les deux. */
	@Test
	fun duration() {
		assertEquals("45${kS}min", Formats.duration(45))
		assertEquals("2${kS}h", Formats.duration(120))
		assertEquals("1${kS}h${kS}30", Formats.duration(90))
	}

	/** Distances en mètres (arrondies à la dizaine) puis en kilomètres, à la française. */
	@Test
	fun distance() {
		assertEquals("850${kS}m", Formats.distance(856.0))
		assertEquals("1,2${kS}km", Formats.distance(1_234.0))
	}

	/** Période d'un voyage d'un jour et de plusieurs jours. */
	@Test
	fun period() {
		val vStart = LocalDate.of(2027, 4, 12).toEpochDay()
		assertEquals("12 avr. 2027", Formats.period(vStart, vStart))
		assertEquals("12 avr. – 13 avr. 2027", Formats.period(vStart, vStart + 1))
	}
}
