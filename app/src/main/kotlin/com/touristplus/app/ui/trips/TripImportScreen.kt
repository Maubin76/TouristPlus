package com.touristplus.app.ui.trips

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.TripRepository
import com.touristplus.app.domain.Formats
import com.touristplus.app.domain.ImportResult
import com.touristplus.app.domain.TripJson
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.SectionHeader
import com.touristplus.app.ui.components.TonalButton
import com.touristplus.app.ui.components.TopBar
import com.touristplus.app.ui.components.label
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Taille maximale d'un fichier JSON lu (pièces jointes en base64 comprises). */
private const val kMaxFileBytes = 30L * 1024 * 1024

/** Délai avant de vérifier le texte saisi, en millisecondes. */
private const val kParseDelay = 250L

/** Nombre d'erreurs affichées avant « et n autres ». */
private const val kShownIssues = 8

/**
 * ViewModel de l'import d'un voyage au format JSON : texte, vérification au fil de la saisie, import.
 */
class TripImportViewModel(private val repository: TripRepository) : ViewModel() {
	/** Texte JSON saisi, collé ou lu dans un fichier. */
	var text by mutableStateOf("")
		private set

	/** Résultat de la vérification du texte, ou null s'il est vide. */
	var result by mutableStateOf<ImportResult?>(null)
		private set

	/** Vrai pendant l'enregistrement du voyage (et le téléchargement des pièces jointes). */
	var importing by mutableStateOf(false)
		private set

	/** Vérification en attente. */
	private var parseJob: Job? = null

	/**
	 * Remplace le texte par [inText] et le vérifie après un court délai.
	 */
	fun updateText(inText: String) {
		text = inText
		parseJob?.cancel()
		if (inText.isBlank()) {
			result = null
			return
		}
		parseJob = viewModelScope.launch {
			delay(kParseDelay)
			result = withContext(Dispatchers.Default) { TripJson.parse(inText) }
		}
	}

	/**
	 * Lit le fichier [inUri] et en fait le texte à importer ; [onFailure] reçoit le message en cas d'échec.
	 */
	fun loadFile(inResolver: ContentResolver, inUri: Uri, onFailure: (String) -> Unit) {
		viewModelScope.launch {
			val vText = withContext(Dispatchers.IO) {
				runCatching {
					inResolver.openInputStream(inUri)?.use { vInput ->
						val vBytes = vInput.readBytes()
						check(vBytes.size <= kMaxFileBytes) { "trop gros" }
						vBytes.toString(Charsets.UTF_8)
					}
				}.getOrNull()
			}
			if (vText == null) onFailure("Impossible de lire ce fichier") else updateText(vText)
		}
	}

	/**
	 * Enregistre le voyage vérifié, puis appelle [inDone] avec son identifiant et les pièces jointes non récupérées.
	 */
	fun import(inDone: (Long, List<String>) -> Unit) {
		val vTrip = result?.trip ?: return
		if (importing) return
		importing = true
		viewModelScope.launch {
			val (vId, vFailed) = repository.importTrip(vTrip, accentFor(vTrip.trip.city))
			importing = false
			inDone(vId, vFailed)
		}
	}
}

/**
 * Import d'un voyage au format JSON TouristPlus (hors maquette, dans le langage de « Nouveau voyage ») :
 * coller ou choisir un fichier, vérification au fil de la saisie, exemple copiable et description du format.
 * [inImported] reçoit l'identifiant du voyage créé.
 */
@Composable
fun TripImportScreen(
	inContainer: AppContainer,
	inBack: () -> Unit,
	inImported: (Long) -> Unit,
) {
	val vModel: TripImportViewModel = viewModel(factory = viewModelFactory { initializer { TripImportViewModel(inContainer.repository) } })
	val vContext = LocalContext.current
	val vClipboard = remember { vContext.getSystemService(ClipboardManager::class.java) }
	var vCopied by remember { mutableStateOf(false) }
	val vOpenFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vUri ->
		if (vUri != null) {
			vModel.loadFile(vContext.contentResolver, vUri, onFailure = { Toast.makeText(vContext, it, Toast.LENGTH_SHORT).show() })
		}
	}
	LaunchedEffect(vCopied) {
		if (vCopied) {
			delay(2_000)
			vCopied = false
		}
	}
	TripImportContent(
		inText = vModel.text,
		inResult = vModel.result,
		inImporting = vModel.importing,
		inCopied = vCopied,
		onBack = inBack,
		onTextChange = vModel::updateText,
		onPickFile = { vOpenFile.launch(arrayOf("application/json", "text/*", "application/octet-stream")) },
		onPaste = {
			val vPasted = vClipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(vContext)?.toString()
			if (vPasted.isNullOrBlank()) {
				Toast.makeText(vContext, "Le presse-papiers est vide", Toast.LENGTH_SHORT).show()
			} else {
				vModel.updateText(vPasted)
			}
		},
		onCopyExample = {
			// Android 13 et plus confirme lui-même la copie : le bouton indique seulement « Exemple copié ».
			vClipboard?.setPrimaryClip(ClipData.newPlainText("Exemple de voyage TouristPlus", TripJson.kExample))
			vCopied = true
		},
		onUseExample = { vModel.updateText(TripJson.kExample) },
		onImport = {
			vModel.import { vId, vFailed ->
				if (vFailed.isNotEmpty()) {
					val vCount = if (vFailed.size == 1) "1 pièce jointe n'a pas pu être récupérée" else "${vFailed.size} pièces jointes n'ont pas pu être récupérées"
					Toast.makeText(vContext, "Voyage importé. $vCount.", Toast.LENGTH_LONG).show()
				}
				inImported(vId)
			}
		},
	)
}

/**
 * Contenu de l'import, sans état extérieur.
 */
@Composable
fun TripImportContent(
	inText: String,
	inResult: ImportResult?,
	inImporting: Boolean,
	inCopied: Boolean,
	onBack: () -> Unit,
	onTextChange: (String) -> Unit,
	onPickFile: () -> Unit,
	onPaste: () -> Unit,
	onCopyExample: () -> Unit,
	onUseExample: () -> Unit,
	onImport: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Column(modifier.fillMaxSize().background(vColors.background).statusBarsPadding().imePadding()) {
		TopBar(onBack = onBack, inTitle = "Importer un voyage")
		Column(
			Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = kScreenPadding, end = kScreenPadding, top = 8.dp, bottom = 16.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp),
		) {
			Text(
				"Collez ou choisissez un fichier JSON au format TouristPlus : le voyage, ses étapes, ses pièces jointes et sa valise sont créés d'un coup.",
				style = MaterialTheme.typography.bodyMedium,
				color = vColors.muted,
			)
			Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
				TonalButton("Choisir un fichier", onPickFile, Modifier.weight(1f), inIcon = TouristIcons.Import, inHeight = 48.dp)
				TonalButton("Coller", onPaste, Modifier.weight(0.7f), inIcon = TouristIcons.Paste, inHeight = 48.dp)
			}
			JsonField(inText, onTextChange)
			if (inResult != null) ImportStatus(inResult)
			SectionHeader("Format attendu", Modifier.padding(top = 8.dp))
			Text(
				"Un objet JSON avec « format » et « version », l'objet « voyage », puis les tableaux facultatifs « etapes » et « valise ». Les clés sont en français, sans accents.",
				style = MaterialTheme.typography.bodyMedium,
				color = vColors.muted,
			)
			ExampleCard(inCopied, onCopyExample, onUseExample)
			FormatReference()
		}
		Box(
			Modifier
				.fillMaxWidth()
				.background(vColors.surface)
				.navigationBarsPadding()
				.padding(start = kScreenPadding, end = kScreenPadding, top = 12.dp, bottom = 16.dp),
		) {
			PrimaryButton(
				if (inImporting) "Import en cours…" else "Importer le voyage",
				onClick = onImport,
				modifier = Modifier.fillMaxWidth(),
				inIcon = TouristIcons.Import,
				inEnabled = inResult?.trip != null && !inImporting,
			)
		}
	}
}

/**
 * Zone de saisie du JSON, à chasse fixe, avec sa propre barre de défilement.
 */
@Composable
private fun JsonField(
	inText: String,
	onTextChange: (String) -> Unit,
) {
	val vColors = Tourist.colors
	val vStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, lineHeight = 18.sp, color = vColors.ink)
	BasicTextField(
		value = inText,
		onValueChange = onTextChange,
		textStyle = vStyle,
		cursorBrush = SolidColor(vColors.brand),
		keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 140.dp, max = 280.dp)
			.clip(RoundedCornerShape(14.dp))
			.background(vColors.surface)
			.border(1.5.dp, vColors.border, RoundedCornerShape(14.dp))
			.padding(14.dp)
			.semantics { contentDescription = "Texte JSON du voyage" },
		decorationBox = { vInner ->
			Box {
				if (inText.isEmpty()) Text("{ \"format\": \"touristplus-voyage\", … }", style = vStyle.copy(color = vColors.muted))
				vInner()
			}
		},
	)
}

/**
 * Résultat de la vérification : résumé du voyage prêt à importer, ou liste des erreurs à corriger.
 */
@Composable
private fun ImportStatus(inResult: ImportResult) {
	val vColors = Tourist.colors
	val vTrip = inResult.trip
	val vError = MaterialTheme.colorScheme.error
	StatusCard {
		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			Icon(
				if (vTrip != null) TouristIcons.CheckCircle else TouristIcons.Alert,
				contentDescription = null,
				tint = if (vTrip != null) vColors.brandStrong else vError,
				modifier = Modifier.size(20.dp),
			)
			Text(
				when {
					vTrip != null -> "Prêt à importer"
					inResult.errors.size == 1 -> "1 erreur à corriger"
					else -> "${inResult.errors.size} erreurs à corriger"
				},
				style = MaterialTheme.typography.titleSmall,
				color = if (vTrip != null) vColors.brandStrong else vError,
			)
		}
		if (vTrip != null) {
			val vData = vTrip.trip
			Text(listOf(vData.city, vData.country).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.titleSmall, color = vColors.ink)
			Text(
				"${vData.kind.label} · ${Formats.compactPeriod(vData.startEpochDay, vData.endEpochDay, true)}",
				style = MaterialTheme.typography.bodyMedium,
				color = vColors.muted,
			)
			Text(
				listOf(
					count(vTrip.places.size, "aucune étape", "étape", "étapes"),
					count(vTrip.attachmentCount, "aucune pièce jointe", "pièce jointe", "pièces jointes"),
					vTrip.tips?.let { count(it.size, "valise vide", "élément de valise", "éléments de valise") } ?: "valise proposée",
				).joinToString(" · "),
				style = MaterialTheme.typography.bodyMedium,
				color = vColors.muted,
			)
		}
		IssueList(inResult.errors.map { it.toString() }, vColors.ink)
		if (inResult.warnings.isNotEmpty()) {
			Text("À savoir", style = MaterialTheme.typography.labelLarge, color = vColors.muted, modifier = Modifier.padding(top = 4.dp))
			IssueList(inResult.warnings.map { it.toString() }, vColors.muted)
		}
	}
}

/**
 * Liste à puces des remarques [inIssues], limitée aux premières.
 */
@Composable
private fun IssueList(
	inIssues: List<String>,
	inColor: androidx.compose.ui.graphics.Color,
) {
	inIssues.take(kShownIssues).forEach { vIssue ->
		Text("• $vIssue", fontSize = 13.sp, lineHeight = 18.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = inColor)
	}
	if (inIssues.size > kShownIssues) {
		Text("et ${inIssues.size - kShownIssues} autres", fontSize = 13.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = Tourist.colors.muted)
	}
}

/**
 * « aucune étape » ([inNone]), « 1 étape » ([inOne]), « 3 étapes » ([inMany]).
 */
private fun count(inCount: Int, inNone: String, inOne: String, inMany: String): String = when (inCount) {
	0 -> inNone
	1 -> "1 $inOne"
	else -> "$inCount $inMany"
}

/**
 * Carte blanche aux coins de 16 dp.
 */
@Composable
private fun StatusCard(inContent: @Composable ColumnScope.() -> Unit) {
	Column(
		Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Tourist.colors.surface).padding(14.dp),
		verticalArrangement = Arrangement.spacedBy(4.dp),
		content = inContent,
	)
}

/**
 * Exemple complet, à chasse fixe et défilant, avec « Copier l'exemple » et « Essayer l'exemple ».
 */
@Composable
private fun ExampleCard(
	inCopied: Boolean,
	onCopyExample: () -> Unit,
	onUseExample: () -> Unit,
) {
	val vColors = Tourist.colors
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		Box(
			Modifier
				.fillMaxWidth()
				.heightIn(max = 260.dp)
				.clip(RoundedCornerShape(16.dp))
				.background(vColors.surface)
				.verticalScroll(rememberScrollState())
				.horizontalScroll(rememberScrollState())
				.padding(14.dp),
		) {
			Text(TripJson.kExample, fontFamily = FontFamily.Monospace, fontSize = 12.sp, lineHeight = 17.sp, color = vColors.ink, softWrap = false)
		}
		Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			PrimaryButton(
				if (inCopied) "Exemple copié" else "Copier l'exemple",
				onClick = onCopyExample,
				modifier = Modifier.weight(1f),
				inIcon = if (inCopied) TouristIcons.CheckCircle else TouristIcons.Copy,
				inHeight = 48.dp,
			)
			TonalButton("L'essayer", onUseExample, Modifier.weight(0.8f), inHeight = 48.dp)
		}
	}
}

/**
 * Description des champs du format, en trois blocs : voyage, étapes, valise.
 */
@Composable
private fun FormatReference() {
	Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
		ReferenceBlock(
			"En tête du fichier",
			listOf(
				"format *" to "toujours « ${TripJson.kFormat} »",
				"version *" to "toujours ${TripJson.kVersion}",
			),
		)
		ReferenceBlock(
			"« voyage » (objet)",
			listOf(
				"ville *" to "nom de la ville visitée",
				"debut *" to "premier jour, AAAA-MM-JJ",
				"fin" to "dernier jour (par défaut : debut), ${TripJson.kMaxDays} jours au plus",
				"nom" to "nom du voyage (par défaut : la ville)",
				"pays, codePays" to "« Portugal », « PT » (conseils du pays)",
				"accent" to "couleur de la destination, #RRVVBB",
				"centre" to "{ latitude, longitude } du centre de la ville",
				"logement" to "{ adresse, latitude, longitude } : départ des parcours",
			),
		)
		ReferenceBlock(
			"« etapes » (tableau d'objets)",
			listOf(
				"nom *" to "nom du lieu",
				"description" to "présentation du lieu, plus détaillée que le nom",
				"jour ou date" to "1 = premier jour, ou AAAA-MM-JJ (par défaut : jour 1)",
				"heure" to "heure d'arrivée, HH:MM",
				"duree" to "durée en minutes (par défaut : 60)",
				"categorie" to TripJson.kCategories.keys.joinToString(", "),
				"transport" to "pour venir de l'étape précédente : " + TripJson.kTransports.keys.joinToString(", "),
				"adresse, notes" to "textes libres (notes : pense-bête personnel)",
				"latitude, longitude" to "position sur la carte (les deux ensemble)",
				"billetNecessaire" to "true ou false",
				"piecesJointes" to "[{ titre, billet, url ou contenuBase64, type, nomFichier }]",
			),
		)
		ReferenceBlock(
			"« valise » (tableau)",
			listOf(
				"texte" to "« Pièce d'identité valide »",
				"ou objet" to "{ libelle *, fait (true/false), detail }",
			),
		)
		Text(
			"* obligatoire. Sans « valise », la valise proposée pour le pays est créée. Les pièces jointes « url » sont téléchargées pendant l'import et gardées hors connexion.",
			fontSize = 13.sp,
			lineHeight = 18.sp,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = Tourist.colors.muted,
		)
	}
}

/**
 * Bloc de la description du format : titre puis lignes « clé — description ».
 */
@Composable
private fun ReferenceBlock(
	inTitle: String,
	inRows: List<Pair<String, String>>,
) {
	val vColors = Tourist.colors
	StatusCard {
		Text(inTitle, style = MaterialTheme.typography.titleSmall, color = vColors.ink, modifier = Modifier.padding(bottom = 4.dp))
		inRows.forEach { (vKey, vText) ->
			Row(Modifier.padding(vertical = 2.dp)) {
				Text(
					vKey,
					fontFamily = FontFamily.Monospace,
					fontSize = 12.5.sp,
					lineHeight = 18.sp,
					fontWeight = FontWeight.Bold,
					color = vColors.brandStrong,
					modifier = Modifier.width(128.dp),
				)
				Text(vText, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.ink, modifier = Modifier.weight(1f))
			}
		}
	}
}
