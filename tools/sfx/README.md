# Sound effects

`composeApp/src/commonMain/composeResources/files/sfx/*.wav` are synthesized by
`generate_sfx.py` (sine and triangle tones, 22.05 kHz mono 16-bit). They are original to this
project, so no third-party licence applies. Regenerate from the repository root with:

```bash
python3 tools/sfx/generate_sfx.py
```
