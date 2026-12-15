"""
Génère les styles MapLibre de la carte de TouristPlus (app/src/main/assets/map/style-clair.json et
style-sombre.json), d'après la carte stylisée de la maquette de Claude Design (docs/design/handoff,
Carte.dc.html) : terre « pierre », parcs verts, eau bleu-gris, rues blanches, presque pas de texte.

Les données viennent d'OpenFreeMap (tuiles vectorielles OpenStreetMap au schéma OpenMapTiles, sans clé).
À relancer à la main après une modification : python ci/carte_style.py
"""
import json
import os

kRoot = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
kOut = os.path.join(kRoot, 'app', 'src', 'main', 'assets', 'map')

# Palettes : maquette (clair) et « bleu nuit » (sombre, section 10 du dossier de passation).
kLight = dict(
	land='#EDECE7', park='#DAEADB', water='#CFE2E6', major='#FFFFFF', minor='#F9FBFA',
	waterText='#5B7F87', text='#8A939E', halo='#EDECE7',
)
kDark = dict(
	land='#1A212C', park='#1D2A2A', water='#16303A', major='#2C3646', minor='#242D3B',
	waterText='#6F95A3', text='#7D8899', halo='#1A212C',
)

# Rues principales (blanches, larges) et secondaires (plus fines), d'après les classes OpenMapTiles.
kMajor = ['motorway', 'trunk', 'primary', 'secondary']
kMinor = ['tertiary', 'minor', 'service']

# Largeur des petites rues et des rues piétonnes selon le zoom.
kMinorWidth = ['interpolate', ['exponential', 1.6], ['zoom'], 13, 0.8, 14, 1.5, 16, 4, 18, 12]

# Préfixes retirés des noms de fleuves (« Fleuve Tage » → « TAGE », comme sur la maquette).
kRiverPrefixes = ['Fleuve ', 'Rivière ', 'Rio ', 'River ', 'Fluss ', 'Fiume ', 'Río ']


def name():
	"""Nom affiché : français s'il existe, sinon le nom local."""
	return ['coalesce', ['get', 'name:fr'], ['get', 'name']]


def river_name():
	"""Nom de fleuve sans son préfixe (« Fleuve Tage » → « Tage »), en majuscules."""
	vExpression = ['var', 'n']
	for vPrefix in reversed(kRiverPrefixes):
		vExpression = ['case', ['==', ['index-of', vPrefix, ['var', 'n']], 0], ['slice', ['var', 'n'], len(vPrefix)], vExpression]
	return ['let', 'n', name(), ['upcase', vExpression]]


def style(inColors, inName):
	"""Style complet pour la palette [inColors]."""
	c = inColors
	return {
		'version': 8,
		'name': inName,
		'glyphs': 'https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf',
		'sources': {'openmaptiles': {'type': 'vector', 'url': 'https://tiles.openfreemap.org/planet'}},
		'layers': [
			{'id': 'terre', 'type': 'background', 'paint': {'background-color': c['land']}},
			{'id': 'parcs', 'type': 'fill', 'source': 'openmaptiles', 'source-layer': 'park', 'paint': {'fill-color': c['park']}},
			{'id': 'vegetation', 'type': 'fill', 'source': 'openmaptiles', 'source-layer': 'landcover',
			 'filter': ['in', ['get', 'class'], ['literal', ['grass', 'wood', 'farmland']]], 'paint': {'fill-color': c['park']}},
			{'id': 'espaces-verts', 'type': 'fill', 'source': 'openmaptiles', 'source-layer': 'landuse',
			 'filter': ['in', ['get', 'class'], ['literal', ['cemetery', 'pitch', 'playground', 'stadium']]], 'paint': {'fill-color': c['park']}},
			{'id': 'eau', 'type': 'fill', 'source': 'openmaptiles', 'source-layer': 'water',
			 'filter': ['!=', ['get', 'brunnel'], 'tunnel'], 'paint': {'fill-color': c['water']}},
			{'id': 'rivieres', 'type': 'line', 'source': 'openmaptiles', 'source-layer': 'waterway',
			 'filter': ['!=', ['get', 'brunnel'], 'tunnel'],
			 'paint': {'line-color': c['water'], 'line-width': ['interpolate', ['linear'], ['zoom'], 10, 1, 16, 6]}},
			{'id': 'petites-rues', 'type': 'line', 'source': 'openmaptiles', 'source-layer': 'transportation', 'minzoom': 13,
			 'filter': ['all', ['in', ['get', 'class'], ['literal', kMinor]], ['!=', ['get', 'brunnel'], 'tunnel']],
			 'layout': {'line-cap': 'round', 'line-join': 'round'},
			 'paint': {'line-color': c['minor'], 'line-width': kMinorWidth}},
			# Rues et places piétonnes (classe « path », sous-classe « pedestrian » d'OpenMapTiles), comme les petites rues.
			{'id': 'places-pietonnes', 'type': 'fill', 'source': 'openmaptiles', 'source-layer': 'transportation', 'minzoom': 13,
			 'filter': ['all', ['==', ['geometry-type'], 'Polygon'], ['==', ['get', 'subclass'], 'pedestrian']],
			 'paint': {'fill-color': c['minor']}},
			{'id': 'rues-pietonnes', 'type': 'line', 'source': 'openmaptiles', 'source-layer': 'transportation', 'minzoom': 13,
			 'filter': ['all', ['==', ['geometry-type'], 'LineString'], ['==', ['get', 'subclass'], 'pedestrian'], ['!=', ['get', 'brunnel'], 'tunnel']],
			 'layout': {'line-cap': 'round', 'line-join': 'round'},
			 'paint': {'line-color': c['minor'], 'line-width': kMinorWidth}},
			{'id': 'grandes-rues', 'type': 'line', 'source': 'openmaptiles', 'source-layer': 'transportation',
			 'filter': ['all', ['in', ['get', 'class'], ['literal', kMajor]], ['!=', ['get', 'brunnel'], 'tunnel']],
			 'layout': {'line-cap': 'round', 'line-join': 'round'},
			 'paint': {'line-color': c['major'], 'line-width': ['interpolate', ['exponential', 1.6], ['zoom'], 10, 1, 13, 3, 15, 7, 17, 16, 18, 26]}},
			{'id': 'noms-eau', 'type': 'symbol', 'source': 'openmaptiles', 'source-layer': 'water_name',
			 'layout': {'text-field': river_name(), 'text-font': ['Noto Sans Bold'], 'text-size': 12, 'text-letter-spacing': 0.17},
			 'paint': {'text-color': c['waterText']}},
			{'id': 'noms-fleuves', 'type': 'symbol', 'source': 'openmaptiles', 'source-layer': 'waterway', 'minzoom': 11,
			 'filter': ['==', ['get', 'class'], 'river'],
			 'layout': {'text-field': river_name(), 'text-font': ['Noto Sans Bold'], 'text-size': 12, 'text-letter-spacing': 0.17,
			            'symbol-placement': 'line', 'symbol-spacing': 600},
			 'paint': {'text-color': c['waterText']}},
			{'id': 'noms-quartiers', 'type': 'symbol', 'source': 'openmaptiles', 'source-layer': 'place', 'minzoom': 14, 'maxzoom': 16.5,
			 'filter': ['in', ['get', 'class'], ['literal', ['quarter', 'neighbourhood']]],
			 'layout': {'text-field': ['upcase', name()], 'text-font': ['Noto Sans Bold'], 'text-size': 10, 'text-letter-spacing': 0.12,
			            'text-max-width': 8},
			 'paint': {'text-color': c['text'], 'text-halo-color': c['halo'], 'text-halo-width': 1.2}},
			{'id': 'noms-rues', 'type': 'symbol', 'source': 'openmaptiles', 'source-layer': 'transportation_name', 'minzoom': 16,
			 'layout': {'text-field': name(), 'text-font': ['Noto Sans Regular'], 'text-size': 11, 'symbol-placement': 'line'},
			 'paint': {'text-color': c['text'], 'text-halo-color': c['halo'], 'text-halo-width': 1.5}},
		],
	}


def main():
	"""Écrit les deux styles."""
	os.makedirs(kOut, exist_ok=True)
	for vColors, vFile, vName in ((kLight, 'style-clair.json', 'TouristPlus clair'), (kDark, 'style-sombre.json', 'TouristPlus sombre')):
		with open(os.path.join(kOut, vFile), 'w', encoding='utf-8') as vOut:
			json.dump(style(vColors, vName), vOut, ensure_ascii=False, indent='\t')
		print(vFile)


if __name__ == '__main__':
	main()
