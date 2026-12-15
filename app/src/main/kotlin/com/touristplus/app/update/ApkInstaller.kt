package com.touristplus.app.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.provider.Settings
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.withContext
import java.io.File

/** Action du résultat de l'installeur du système (reçu par [UpdateInstallReceiver]). */
private const val kInstallAction = "com.touristplus.app.action.INSTALL_STATUS"

/**
 * Résultat d'une installation, tel que l'installeur du système le rapporte (un succès n'arrive guère :
 * Android ferme l'application pour la remplacer).
 */
sealed interface InstallEvent {
	/** Installation terminée. */
	data object Done : InstallEvent

	/**
	 * Installation refusée ou annulée.
	 *
	 * @property message raison lisible.
	 */
	data class Failed(val message: String) : InstallEvent
}

/**
 * Installation d'un APK téléchargé.
 */
interface ApkInstaller {
	/** Résultats des installations lancées. */
	val events: SharedFlow<InstallEvent>

	/**
	 * Vrai si l'utilisateur a autorisé l'application à installer des applications (« Installer des
	 * applications inconnues »).
	 */
	fun canInstall(): Boolean

	/**
	 * Ouvre l'écran d'Android où donner cette autorisation.
	 */
	fun openPermission()

	/**
	 * Confie l'APK [inApk] à l'installeur du système ; le résultat arrive par [events]. L'installation se
	 * fait sans écran de confirmation quand l'application a elle-même installé sa version actuelle.
	 */
	suspend fun install(inApk: File)
}

/**
 * Installation par PackageInstaller : session alimentée avec l'APK, puis résultat reçu par
 * [UpdateInstallReceiver].
 */
class PackageApkInstaller(private val context: Context) : ApkInstaller {
	/** Résultats des installations lancées. */
	override val events: SharedFlow<InstallEvent> = InstallEvents.flow

	/**
	 * Autorisation d'installer.
	 */
	override fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

	/**
	 * Écran de l'autorisation, pour cette application.
	 */
	override fun openPermission() {
		context.startActivity(
			Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
		)
	}

	/**
	 * Ouvre une session, y copie l'APK [inApk] et la valide.
	 */
	override suspend fun install(inApk: File) = withContext(Dispatchers.IO) {
		val vInstaller = context.packageManager.packageInstaller
		val vParams = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
			setAppPackageName(context.packageName)
			setSize(inApk.length())
			setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
		}
		val vId = vInstaller.createSession(vParams)
		vInstaller.openSession(vId).use { vSession ->
			vSession.openWrite("TouristPlus.apk", 0, inApk.length()).use { vOutput ->
				inApk.inputStream().use { it.copyTo(vOutput) }
				vSession.fsync(vOutput)
			}
			val vIntent = Intent(kInstallAction).setPackage(context.packageName)
			// Intention modifiable : l'installeur y ajoute son résultat.
			val vPending = PendingIntent.getBroadcast(context, vId, vIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
			vSession.commit(vPending.intentSender)
		}
	}
}

/**
 * Canal des résultats d'installation, du récepteur vers l'interface.
 */
object InstallEvents {
	/** Résultats (le dernier est rejoué à un abonné qui arrive après lui). */
	val flow = MutableSharedFlow<InstallEvent>(replay = 1, extraBufferCapacity = 4)
}

/**
 * Reçoit le résultat de l'installeur du système : confirmation demandée (ouvre son écran), succès ou
 * échec (transmis à l'interface).
 */
class UpdateInstallReceiver : BroadcastReceiver() {
	/**
	 * Résultat [inIntent] reçu (statut, message, écran de confirmation).
	 */
	override fun onReceive(
		inContext: Context,
		inIntent: Intent,
	) {
		when (val vStatus = inIntent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
			PackageInstaller.STATUS_PENDING_USER_ACTION -> {
				inIntent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)?.let { inContext.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
			}
			PackageInstaller.STATUS_SUCCESS -> InstallEvents.flow.tryEmit(InstallEvent.Done)
			else -> InstallEvents.flow.tryEmit(InstallEvent.Failed(installMessage(vStatus, inIntent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))))
		}
	}
}

/**
 * Message lisible d'un échec [inStatus] de l'installeur, [inMessage] étant son message technique.
 */
internal fun installMessage(
	inStatus: Int,
	inMessage: String?,
): String = when (inStatus) {
	PackageInstaller.STATUS_FAILURE_ABORTED -> "installation annulée"
	PackageInstaller.STATUS_FAILURE_CONFLICT -> "l'APK n'est pas signé avec la même clé que l'application installée (version de développement ?)"
	PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> "APK incompatible avec ce téléphone"
	PackageInstaller.STATUS_FAILURE_STORAGE -> "pas assez de place sur le téléphone"
	PackageInstaller.STATUS_FAILURE_BLOCKED -> "installation bloquée par le téléphone"
	else -> inMessage ?: "échec de l'installation"
}
