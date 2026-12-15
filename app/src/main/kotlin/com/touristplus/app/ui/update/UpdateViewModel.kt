package com.touristplus.app.ui.update

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.AppSettings
import com.touristplus.app.BuildConfig
import com.touristplus.app.update.ApkInstaller
import com.touristplus.app.update.InstallEvent
import com.touristplus.app.update.ReleaseSource
import com.touristplus.app.update.UpdateCheck
import com.touristplus.app.update.UpdateOffer
import com.touristplus.app.update.checkUpdate
import com.touristplus.app.update.downloadAsset
import com.touristplus.app.update.sizeLabel
import com.touristplus.app.ui.theme.Tourist
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

/** Explication de l'autorisation d'installer, demandée avant la première mise à jour. */
private const val kNeedPermission =
	"Android doit d'abord autoriser TouristPlus à installer des applications : active « Autoriser depuis cette source » dans l'écran qui s'ouvre, puis reviens ici."

/**
 * État de la fenêtre de mise à jour.
 *
 * @property offer mise à jour proposée.
 * @property progress avancement du téléchargement, de 0 à 1, ou null avant le téléchargement.
 * @property error échec du téléchargement ou de l'installation, ou null.
 * @property notice explication propre au téléphone (autorisation à donner), ou null.
 * @property action libellé du bouton principal.
 */
data class UpdateUiState(
	val offer: UpdateOffer,
	val progress: Float? = null,
	val error: String? = null,
	val notice: String? = null,
	val action: String = "Mettre à jour",
)

/**
 * Mises à jour sur le téléphone (même système que PatrimoinePlus) : vérification au lancement si
 * [inAutoCheck] (release seulement : un APK de développement n'a pas la signature des releases), fenêtre,
 * téléchargement vérifié dans le cache, puis installation par l'installeur du système ; réglages
 * (interrupteur, « Vérifier maintenant »). [inVersion] est la version installée.
 */
class UpdateViewModel(
	private val inSettings: AppSettings,
	private val inSource: ReleaseSource,
	private val inInstaller: ApkInstaller,
	private val inCacheDir: File,
	private val inVersion: String,
	inAutoCheck: Boolean,
) : ViewModel() {
	/** Fenêtre de mise à jour, ou null. */
	private val mutableState = MutableStateFlow<UpdateUiState?>(null)

	/** Téléchargement en cours. */
	private var download: Job? = null

	/** APK téléchargé et vérifié, en attente de l'autorisation d'installer. */
	private var apk: File? = null

	/** Fenêtre de mise à jour, ou null. */
	val state: StateFlow<UpdateUiState?> = mutableState.asStateFlow()

	/** Version installée. */
	val version: String = inVersion

	/** Vérification au lancement activée. */
	val enabled: StateFlow<Boolean> = inSettings.updatesEnabled

	init {
		if (inAutoCheck && inSettings.updatesEnabled.value) {
			viewModelScope.launch {
				val vCheck = checkUpdate(inSource, inVersion, inSettings.ignoredUpdate)
				if (vCheck is UpdateCheck.Available) mutableState.value = UpdateUiState(vCheck.offer)
			}
		}
		viewModelScope.launch {
			inInstaller.events.collect { vEvent ->
				if (vEvent is InstallEvent.Failed) mutableState.update { it?.copy(progress = null, error = "La mise à jour a échoué : ${vEvent.message}.") }
			}
		}
	}

	/**
	 * Vérification demandée depuis les réglages : fenêtre (même pour une version ignorée), ou message « à
	 * jour » ou « injoignable » passé à [onMessage].
	 */
	fun checkNow(onMessage: (String) -> Unit) {
		viewModelScope.launch {
			when (val vCheck = checkUpdate(inSource, inVersion)) {
				is UpdateCheck.Available -> mutableState.value = UpdateUiState(vCheck.offer)
				UpdateCheck.UpToDate -> onMessage("TouristPlus est à jour (version $inVersion).")
				UpdateCheck.Unreachable -> onMessage("Vérification impossible : GitHub est injoignable.")
			}
		}
	}

	/**
	 * « Mettre à jour » : télécharge l'APK et vérifie son empreinte, puis l'installe ; sans autorisation
	 * d'installer, ouvre l'écran d'Android pour la donner (l'installation reprend au retour).
	 */
	fun update() {
		val vState = mutableState.value ?: return
		if (download?.isActive == true) return
		apk?.takeIf { it.exists() }?.let { return installOrAsk(it) }
		mutableState.value = vState.copy(progress = 0f, error = null)
		download = viewModelScope.launch {
			try {
				val vApk = downloadAsset(vState.offer.asset, File(File(inCacheDir, "updates"), vState.offer.asset.name)) { vProgress ->
					mutableState.update { it?.copy(progress = vProgress) }
				}
				apk = vApk
				installOrAsk(vApk)
			} catch (inCancel: CancellationException) {
				mutableState.update { it?.copy(progress = null) }
				throw inCancel
			} catch (inError: Exception) {
				mutableState.update { it?.copy(progress = null, error = "La mise à jour a échoué : ${inError.message ?: "erreur inconnue"}.") }
			}
		}
	}

	/**
	 * Installe l'APK [inApk] si l'autorisation est donnée ; sinon l'explique et ouvre l'écran d'Android.
	 */
	private fun installOrAsk(inApk: File) {
		if (!inInstaller.canInstall()) {
			mutableState.update { it?.copy(progress = null, notice = kNeedPermission, action = "Installer") }
			inInstaller.openPermission()
			return
		}
		mutableState.update { it?.copy(progress = 1f, notice = null) }
		viewModelScope.launch {
			try {
				inInstaller.install(inApk)
			} catch (inError: Exception) {
				mutableState.update { it?.copy(progress = null, error = "La mise à jour a échoué : ${inError.message ?: "erreur inconnue"}.") }
			}
		}
	}

	/**
	 * Retour dans l'application : si l'APK attendait l'autorisation et qu'elle est maintenant donnée,
	 * l'installation reprend.
	 */
	fun onResume() {
		val vApk = apk ?: return
		if (mutableState.value?.notice == kNeedPermission && inInstaller.canInstall()) installOrAsk(vApk)
	}

	/**
	 * Interrompt le téléchargement ; la fenêtre reste ouverte.
	 */
	fun cancel() {
		download?.cancel()
		download = null
		mutableState.update { it?.copy(progress = null) }
	}

	/**
	 * Ferme la fenêtre ; la question reviendra au prochain lancement.
	 */
	fun later() {
		cancel()
		mutableState.value = null
	}

	/**
	 * Ne plus proposer la version de la fenêtre.
	 */
	fun ignore() {
		val vVersion = mutableState.value?.offer?.version ?: return
		later()
		inSettings.setIgnoredUpdate(vVersion)
	}

	/**
	 * Active ou coupe ([inOn]) la vérification au lancement.
	 */
	fun setEnabled(inOn: Boolean) = inSettings.setUpdatesEnabled(inOn)
}

/**
 * Mises à jour de l'application, partagées par toute l'activité (la fenêtre de l'accueil et les
 * réglages utilisent la même instance).
 */
@Composable
fun rememberUpdates(inContainer: AppContainer): UpdateViewModel {
	val vActivity = LocalActivity.current as ComponentActivity
	return viewModel(
		viewModelStoreOwner = vActivity,
		factory = viewModelFactory {
			initializer {
				UpdateViewModel(
					inSettings = inContainer.settings,
					inSource = inContainer.releases,
					inInstaller = inContainer.installer,
					inCacheDir = vActivity.cacheDir,
					inVersion = BuildConfig.VERSION_NAME,
					inAutoCheck = !BuildConfig.DEBUG,
				)
			}
		},
	)
}

/**
 * Fenêtre de mise à jour, affichée quand une nouvelle version est proposée ; reprend l'installation au
 * retour de l'écran d'autorisation.
 */
@Composable
fun UpdatePrompt(inUpdates: UpdateViewModel) {
	val vState by inUpdates.state.collectAsStateWithLifecycle()
	LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { inUpdates.onResume() }
	vState?.let { vCurrent ->
		UpdateDialog(vCurrent, onUpdate = inUpdates::update, onLater = inUpdates::later, onIgnore = inUpdates::ignore, onCancel = inUpdates::cancel)
	}
}

/**
 * Fenêtre « nouvelle version disponible » : version proposée et installée, taille du fichier, puis
 * « Mettre à jour », « Plus tard » et « Ignorer cette version ». Pendant le téléchargement : barre
 * d'avancement et « Annuler ».
 */
@Composable
fun UpdateDialog(
	inState: UpdateUiState,
	onUpdate: () -> Unit,
	onLater: () -> Unit,
	onIgnore: () -> Unit,
	onCancel: () -> Unit,
) {
	val vColors = Tourist.colors
	val vOffer = inState.offer
	val vLoading = inState.progress != null && inState.error == null
	AlertDialog(
		onDismissRequest = { if (!vLoading) onLater() },
		containerColor = vColors.surface,
		shape = RoundedCornerShape(24.dp),
		title = { Text("TouristPlus ${vOffer.version} est disponible", style = MaterialTheme.typography.titleLarge, color = vColors.ink) },
		text = {
			// Largeur du texte : la barre d'avancement ne doit pas élargir la fenêtre.
			Column(Modifier.width(IntrinsicSize.Max), verticalArrangement = Arrangement.spacedBy(12.dp)) {
				Text(
					"Tu as la version ${vOffer.current}. Téléchargement : ${sizeLabel(vOffer.asset.size)}.",
					style = MaterialTheme.typography.bodyMedium,
					color = vColors.muted,
				)
				inState.notice?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = vColors.ink) }
				if (vLoading) {
					val vProgress = inState.progress
					val vPercent = (vProgress * 100).roundToInt()
					LinearProgressIndicator(
						progress = { vProgress },
						color = vColors.brand,
						trackColor = vColors.brandTint,
						strokeCap = StrokeCap.Round,
						modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Téléchargement à $vPercent %" },
					)
					Text(
						if (vPercent >= 100) "Installation…" else "Téléchargement… $vPercent %",
						style = MaterialTheme.typography.bodyMedium,
						color = vColors.muted,
					)
				}
				inState.error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
			}
		},
		confirmButton = {
			if (vLoading) {
				TextButton(onClick = onCancel) {
					Text("Annuler", style = MaterialTheme.typography.labelLarge, color = vColors.muted)
				}
			} else {
				TextButton(onClick = onUpdate) {
					Text(if (inState.error != null) "Réessayer" else inState.action, style = MaterialTheme.typography.labelLarge, color = vColors.brandStrong)
				}
			}
		},
		dismissButton = {
			if (!vLoading) {
				Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
					TextButton(onClick = onIgnore) {
						Text("Ignorer cette version", style = MaterialTheme.typography.labelLarge, color = vColors.muted)
					}
					TextButton(onClick = onLater) {
						Text("Plus tard", style = MaterialTheme.typography.labelLarge, color = vColors.muted)
					}
				}
			}
		},
	)
}
