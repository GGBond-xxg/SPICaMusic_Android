# SPICa Music launcher artwork

The default icon uses a white background and four rounded equalizer bars with
red, yellow, green and blue gradients. The mark occupies 44 dp of the 108 dp
adaptive canvas (61% of the launcher's 72 dp visible viewport), leaving 14 dp of
horizontal inset on each side. Android launchers
choose the adaptive outline; the legacy PNGs and standalone artwork are circular.

The Material You monochrome layer uses exactly the same alpha silhouette as the
color foreground. Its colors come from the launcher theme, not the color artwork.

## Files

- `preview.png`: normal, example light/dark themed, and spare glass previews.
- `four-color-round.png`: 1024 px circular default artwork.
- `glass-round.png`: 1024 px circular glass alternative, not enabled in the app.
- `*-adaptive-foreground.png`: 432 px transparent adaptive layers.
- `sources/`: original imagegen outputs, retained for repeatable exports.
- `previous/`: original xxxhdpi resources, retained as a backup.

Run `python tools/export_launcher_icons.py` with Pillow installed to reproduce
the five density folders and previews. The exporter only packages the generated
artwork: it trims transparent padding, removes nearly invisible alpha residue,
scales the mark, and derives the monochrome mask and circular composites.

To use the glass option later, change `load_art("four-color")` in `main()` to
`load_art("glass")` and rerun the exporter. The glass source remains outside APK
resources until selected.

## Generation

Created with the built-in imagegen tool. References: the original launcher icon
for the four-bar rhythm, and the user's color-wheel and glass-Q images for color
and material only. No lettering from the reference was used.

Default prompt: retain four separate upright, equally thick round-ended audio
bars, vertically centered, with the first short, second tallest, third slightly
shorter, and fourth shortest. Remove the old black background. Use Google-like
red #EA4335, yellow #FBBC04, green #34A853 and blue #4285F4 in smooth transitions:
warm red/yellow at left, red to yellow to green on the tallest bar, blue to green
on the third, and blue/cyan on the fourth. Crisp flat silhouette, no glass,
shadows, outlines, letters or background tile. Large centered transparent asset.

Glass prompt: preserve the same four-bar arrangement and color layout, changing
only the material to polished translucent colored thin glass with restrained
edge refraction and upper-left highlights. Keep saturated colors and legibility
at 48 px, clean edges, transparent background, no tile, letters or external shadow.
