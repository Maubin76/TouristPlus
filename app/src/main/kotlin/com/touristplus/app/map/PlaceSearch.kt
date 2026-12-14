package com.touristplus.app.map

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Résultat d'une recherche de lieu.
 *
 * @property name nom court (nom du lieu ou première partie de l'adresse).
 * @property address adresse complète.
 * @property latitude latitude.
 * @property longitude longitude.
 * @property country pays, ou texte vide s'il est inconnu.
 * @property countryCode code ISO 3166-1 alpha-2 du pays (majuscules), ou texte vide.
 */
data class SearchResult(
	val name: String,
	val address: String,
	val latitude: Double,
	val longitude: Double,
	val country: String = "",
	val countryCode: String = "",
)

/**
 * Recherche de lieux et d'adresses : géocodeur du téléphone d'abord, puis Nominatim (OpenStreetMap)
 * s'il est absent ou ne trouve rien. Une recherche n'est lancée qu'à la demande de l'utilisateur,
 * ce qui respecte la limite d'une requête par seconde de Nominatim.
 */
class PlaceSearch(private val context: Context) {
	/**
	 * Lieux correspondant à [inQuery], au plus [inMax].
	 */
	suspend fun search(inQuery: String, inMax: Int = 6): List<SearchResult> {
		if (inQuery.isBlank()) return emptyList()
		val vLocal = if (Geocoder.isPresent()) geocode(inQuery, inMax) else emptyList()
		return vLocal.ifEmpty { nominatim(inQuery, inMax) }
	}

	/**
	 * Adresse du point ([inLatitude], [inLongitude]), ou null si elle est inconnue.
	 */
	suspend fun reverse(inLatitude: Double, inLongitude: Double): String? {
		if (!Geocoder.isPresent()) return null
		return suspendCancellableCoroutine { vContinuation ->
			runCatching {
				Geocoder(context, Locale.FRENCH).getFromLocation(inLatitude, inLongitude, 1, object : Geocoder.GeocodeListener {
					override fun onGeocode(inAddresses: MutableList<Address>) {
						vContinuation.resume(inAddresses.firstOrNull()?.getAddressLine(0))
					}

					override fun onError(inMessage: String?) {
						vContinuation.resume(null)
					}
				})
			}.onFailure { vContinuation.resume(null) }
		}
	}

	/**
	 * Recherche par le géocodeur du téléphone.
	 */
	private suspend fun geocode(inQuery: String, inMax: Int): List<SearchResult> = suspendCancellableCoroutine { vContinuation ->
		runCatching {
			Geocoder(context, Locale.FRENCH).getFromLocationName(inQuery, inMax, object : Geocoder.GeocodeListener {
				override fun onGeocode(inAddresses: MutableList<Address>) {
					vContinuation.resume(inAddresses.map { it.toResult() })
				}

				override fun onError(inMessage: String?) {
					vContinuation.resume(emptyList())
				}
			})
		}.onFailure { vContinuation.resume(emptyList()) }
	}

	/**
	 * Recherche par Nominatim, le géocodeur d'OpenStreetMap.
	 */
	private suspend fun nominatim(inQuery: String, inMax: Int): List<SearchResult> = withContext(Dispatchers.IO) {
		runCatching {
			val vUrl = URL("https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=$inMax&accept-language=fr&q=" + URLEncoder.encode(inQuery, "UTF-8"))
			val vConnection = vUrl.openConnection() as HttpURLConnection
			vConnection.setRequestProperty("User-Agent", context.packageName)
			vConnection.connectTimeout = kTimeout
			vConnection.readTimeout = kTimeout
			val vText = vConnection.inputStream.bufferedReader().use { it.readText() }
			val vArray = JSONArray(vText)
			(0 until vArray.length()).map { vIndex ->
				val vItem = vArray.getJSONObject(vIndex)
				val vAddress = vItem.optString("display_name")
				val vDetails = vItem.optJSONObject("address")
				SearchResult(
					name = vItem.optString("name").ifBlank { vAddress.substringBefore(',') },
					address = vAddress,
					latitude = vItem.getString("lat").toDouble(),
					longitude = vItem.getString("lon").toDouble(),
					country = vDetails?.optString("country").orEmpty(),
					countryCode = vDetails?.optString("country_code").orEmpty().uppercase(),
				)
			}
		}.getOrDefault(emptyList())
	}

	/**
	 * Résultat de recherche tiré d'une adresse du géocodeur.
	 */
	private fun Address.toResult(): SearchResult {
		val vLine = getAddressLine(0) ?: listOfNotNull(featureName, locality).joinToString(", ")
		return SearchResult(
			name = featureName?.takeIf { it != subThoroughfare } ?: vLine.substringBefore(','),
			address = vLine,
			latitude = latitude,
			longitude = longitude,
			country = countryName.orEmpty(),
			countryCode = countryCode.orEmpty().uppercase(),
		)
	}

	companion object {
		/** Délai de connexion et de lecture de Nominatim, en millisecondes. */
		private const val kTimeout = 10_000
	}
}
