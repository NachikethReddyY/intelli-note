# Hosting Inteli Note

The static site in `site/` needs no build. From the repository root, run
`python3 -m http.server 8000 --bind 127.0.0.1 --directory site` and open
[the landing page](http://127.0.0.1:8000/) and [the policy](http://127.0.0.1:8000/privacy/).
Keep the bundled Geist fonts and their SIL Open Font License together.

## GitHub Pages

1. Review the policy against the shipping Android build, especially backup, media and network behavior. Update the policy date when it changes.
2. GitHub Pages serves the root of the `gh-pages` branch. In a separate clone of that branch, replace the published files with the contents of `site/`, including `.nojekyll`. Keep the clone’s `.git` directory.
3. Review the diff, commit the site files and push to `gh-pages`. Pushing to `main` also triggers an Android release.
4. Verify both public URLs before submitting the privacy URL to Google Play.

- https://nachikethreddyy.github.io/intelli-note/
- https://nachikethreddyy.github.io/intelli-note/privacy/
