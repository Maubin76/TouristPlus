"""
Génère l'icône de TouristPlus, style « Ombre longue » (repris de ChessPlus) : carte pliée en trois volets,
crème, avec un parcours et un repère en creux, et son ombre plate à 45°, sur le bleu #5784BA de l'application.

Produit, pour chaque densité, les trois calques de l'icône adaptative (res/mipmap-*/ic_launcher_*.png),
l'image de référence docs/design/icones/icone-ombre-longue.png (1024 px), son SVG, la version monochrome
et un aperçu en 48 px (masques carré arrondi et cercle). Le rendu passe par Edge sans fenêtre (headless),
sous Windows ; à relancer à la main seulement : python ci/icone.py
"""
import os
import subprocess
import tempfile

kRoot = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
kEdge = r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe'

# Couleurs : fond bleu de l'application (HSL 213°, 42 %, 53 %, choisi par Mathieu le 2026-12-14),
# ombre (même teinte, 6 points de luminosité en moins), sujet crème.
kBlue = '#5784BA'
kShadow = '#4774AC'
kCream = '#F4F2EE'

# Carte pliée en trois volets, dans un repère 0..100 : arêtes en zigzag (plis). Le volet de droite,
# à moitié replié vers l'arrière, est plus étroit. Les zigzags remplacent ici le bas coupé net du style,
# sans quoi la silhouette se lit comme un immeuble.
kMap = 'M14 18 L38 9 L62 18 L80 6 L80 80 L62 90 L38 81 L14 90 Z'
# Pli central, en creux : la carte est « à moitié pliée ».
kFold = 'M62 23 L62 85'
# Parcours en creux : une grande courbe régulière qui monte du bas du premier volet vers le repère.
kRoute = 'M22 83 C22 62 50 72 50 50'
# Repère (triangle pointe en bas), en creux, au bout du parcours.
kPin = 'M42 29 L58 29 L50 43 Z'

# Épaisseur des traits en creux : 1,7 % de l'icône, soit 2,6 dans le repère du sujet (échelle 0,65).
kStroke = 2.6

# Sujet centré dans le carré visible de l'icône (repère 0..100 = zone visible de 72 dp), légèrement à gauche.
kPlace = 'translate(49 50) scale(0.65) translate(-47 -48)'

# Ombre : copies de la carte décalées à 45°, jusqu'au bord du calque de 108 dp.
kShadowStep = 0.25
kShadowCount = 440

# Calque de 108 dp autour de la zone visible de 72 dp : de -25 à 125 dans le repère 0..100.
kLayerBox = '-25 -25 150 150'

# Densités Android : taille du calque en pixels.
kDensities = {'mdpi': 108, 'hdpi': 162, 'xhdpi': 216, 'xxhdpi': 324, 'xxxhdpi': 432}


def shadow():
	"""Ombre longue : copies de la carte décalées à 45°."""
	vCopies = ''.join(f'<path transform="translate({i * kShadowStep} {i * kShadowStep})" d="{kMap}"/>' for i in range(1, kShadowCount))
	return f'<g transform="{kPlace}" fill="{kShadow}">{vCopies}</g>'


def details(inColor):
	"""Pli, parcours et repère, dans la couleur [inColor]."""
	return (
		f'<path d="{kFold}" fill="none" stroke="{inColor}" stroke-width="{kStroke}" stroke-linecap="butt"/>'
		f'<path d="{kRoute}" fill="none" stroke="{inColor}" stroke-width="{kStroke}" stroke-linecap="butt"/>'
		f'<path d="{kPin}" fill="{inColor}"/>'
	)


def subject(inCut):
	"""Carte crème, détails dans la couleur [inCut]."""
	return f'<g transform="{kPlace}"><path d="{kMap}" fill="{kCream}"/>{details(inCut)}</g>'


def monochrome():
	"""Silhouette blanche, détails évidés (icônes à thème d'Android)."""
	return (
		'<defs><mask id="trous"><rect x="-25" y="-25" width="150" height="150" fill="white"/>'
		f'<g transform="{kPlace}">{details("black")}</g></mask></defs>'
		f'<g mask="url(#trous)"><g transform="{kPlace}"><path d="{kMap}" fill="white"/></g></g>'
	)


def svg(inBody, inSize, inBox=kLayerBox):
	"""Document SVG carré de [inSize] pixels."""
	return f'<svg xmlns="http://www.w3.org/2000/svg" width="{inSize}" height="{inSize}" viewBox="{inBox}">{inBody}</svg>'


def render(inHtml, inWidth, inHeight, inPath):
	"""Rend un fragment HTML en PNG transparent avec Edge sans fenêtre."""
	with tempfile.TemporaryDirectory() as vDir:
		vFile = os.path.join(vDir, 'icone.html')
		with open(vFile, 'w', encoding='utf-8') as vOut:
			vOut.write(f'<html><body style="margin:0;background:transparent">{inHtml}</body></html>')
		subprocess.run(
			[
				kEdge, '--headless=new', '--disable-gpu', '--hide-scrollbars', '--default-background-color=00000000',
				f'--screenshot={inPath}', f'--window-size={inWidth},{inHeight}', 'file:///' + vFile.replace(os.sep, '/'),
			],
			check=True,
			capture_output=True,
		)


def reference():
	"""Icône de référence : zone visible seule, fond compris."""
	return f'<rect width="100" height="100" fill="{kBlue}"/>' + shadow() + subject(kBlue)


def preview(inPath):
	"""Aperçu en 48 px (carré arrondi, cercle) et en 96 px, sur fond clair puis sombre."""
	vIcon = svg(reference(), 48, '0 0 100 100')
	vBig = svg(reference(), 96, '0 0 100 100')
	vCells = ''
	for vBackground in ('#FFFFFF', '#202124'):
		vCells += (
			f'<div style="display:flex;gap:24px;padding:24px;background:{vBackground};align-items:center">'
			f'<div style="width:48px;height:48px;border-radius:12px;overflow:hidden">{vIcon}</div>'
			f'<div style="width:48px;height:48px;border-radius:50%;overflow:hidden">{vIcon}</div>'
			f'<div style="width:96px;height:96px;border-radius:50%;overflow:hidden">{vBig}</div>'
			f'<div style="width:96px;height:96px;background:{kBlue}">{svg(monochrome(), 96)}</div></div>'
		)
	render(vCells, 360, 288, inPath)


def main():
	"""Calques de chaque densité, puis image, SVG, monochrome et aperçu de référence."""
	vLayers = {
		'background': f'<rect x="-25" y="-25" width="150" height="150" fill="{kBlue}"/>',
		'foreground': shadow() + subject(kBlue),
		'monochrome': monochrome(),
	}
	for vDensity, vSize in kDensities.items():
		vDir = os.path.join(kRoot, 'app', 'src', 'main', 'res', f'mipmap-{vDensity}')
		os.makedirs(vDir, exist_ok=True)
		for vName, vBody in vLayers.items():
			vPath = os.path.join(vDir, f'ic_launcher_{vName}.png')
			render(svg(vBody, vSize), vSize, vSize, vPath)
			print(vPath)
	vDocs = os.path.join(kRoot, 'docs', 'design', 'icones')
	os.makedirs(vDocs, exist_ok=True)
	vReference = svg(reference(), 1024, '0 0 100 100')
	with open(os.path.join(vDocs, 'icone-ombre-longue.svg'), 'w', encoding='utf-8') as vFile:
		vFile.write(vReference)
	render(vReference, 1024, 1024, os.path.join(vDocs, 'icone-ombre-longue.png'))
	render(svg(monochrome(), 1024, '0 0 100 100'), 1024, 1024, os.path.join(vDocs, 'icone-monochrome.png'))
	preview(os.path.join(vDocs, 'icone-apercu-48px.png'))
	print('docs/design/icones : icone-ombre-longue.png, icone-monochrome.png, icone-apercu-48px.png')


if __name__ == '__main__':
	main()
