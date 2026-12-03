# Glass Blast Blender artwork pipeline

The procedural source in `render_glass_blast_assets.py` creates the original hero crystal cluster, trophy and achievement medal.

## Render

The GitHub Actions workflow `.github/workflows/render-blender-assets.yml` runs Blender 4.2 in headless mode. It writes transparent PNGs directly into Android's valid `app/src/main/res/drawable-nodpi/` resource directory (not a nested folder), validates all expected files, uploads a review artifact and commits changed renders to this feature branch.

For a local render from the repository root:

```bash
blender -b --python tools/blender/render_glass_blast_assets.py -- --output-dir app/src/main/res/drawable-nodpi --resolution 1024
```

## Quality gate

A successful render and Android build only prove that the pipeline and resources are valid. They do not establish visual acceptance. Inspect the transparent PNGs at actual UI scale for convincing glass depth, controlled reflections, clean silhouettes, no dark/flat facets and polished trophy/medal detailing before wiring them into screens. Keep the Compose prototypes until the rendered artwork passes that review.
