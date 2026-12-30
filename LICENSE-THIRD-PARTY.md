# Third-party material

| What | Licence | How it is used |
|---|---|---|
| [Lawnicons](https://github.com/LawnchairLauncher/lawnicons) glyphs and app mapping | Apache-2.0, full text in `tools/icons/data/lawnicons/LICENSE` and `app/src/main/assets/licences/apache-2.0.txt` | **Modified.** The line art is redrawn with thinner lines and solid details, and placed on colour tiles. Used for apps Arcticons does not cover. The icons derived from it stay Apache-2.0. Pinned commit in `UPSTREAM_COMMIT`. |
| [Arcticons](https://github.com/Arcticons-Team/Arcticons) line icons | CC BY-SA 4.0, full text in `app/src/main/assets/licences/cc-by-sa-4.0.txt` | **Modified and used.** Lines redrawn thinner in black (white on dark tiles) and placed on colour tiles with a hard shadow. The modified icons are licensed CC BY-SA 4.0. Pinned commit in `tools/icons/data/arcticons/UPSTREAM_COMMIT`. |
| Arcticons `appfilter.xml` (app mapping) | GPL-3.0, full text in `app/src/main/assets/licences/gpl-3.0.txt` | **Used.** The component to icon mapping is merged with the Lawnicons one by the generator. |
| [Simple Icons](https://github.com/simple-icons/simple-icons) brand colours | CC0-1.0 | Hex values only. None of its artwork is used. |
| [SVG Logos](https://github.com/gilbarbara/logos) main colours | CC0-1.0 | Hex values only. None of its artwork is used. |
| [Dashboard Icons](https://github.com/homarr-labs/dashboard-icons) main colours | Apache-2.0 | Hex values only. None of its artwork is used. |
| [Bricolage Grotesque](https://github.com/googlefonts/bricolage) | OFL-1.1, full text in `app/src/main/assets/licences/bricolage-grotesque-ofl.txt` | Bundled variable font for display text, headings and titles. Unmodified. |
| [Plus Jakarta Sans](https://github.com/googlefonts/PlusJakartaSans) | OFL-1.1, full text in `app/src/main/assets/licences/plus-jakarta-sans-ofl.txt` | Bundled variable font for body text and labels. Unmodified. |
| AndroidX, Jetpack Compose, Kotlin | Apache-2.0, full text in `app/src/main/assets/licences/apache-2.0.txt` | App libraries. |

## Attribution

Icons are based on Arcticons by the Arcticons Team and contributors (github.com/Arcticons-Team/Arcticons), licensed CC BY-SA 4.0 (creativecommons.org/licenses/by-sa/4.0). Changes: lines redrawn thinner in black (white on dark tiles) and placed on colour tiles with a hard shadow. These modified icons are licensed CC BY-SA 4.0. App mapping from Arcticons, GPL-3.0.

The same text is in the app, under Settings, Licences. Each icon dialog names the source of its icon, and the sixth column of `catalog.tsv` records it (`arcticons`, `lawnicons` or `original`). Icons derived from Lawnicons stay Apache-2.0. The app itself is GPL-3.0, see `LICENSE`.

Folder, app drawer and miscellaneous artwork is original (`tools/icons/original.py`), and so are the line drawings of popular apps in `tools/icons/apps.py`. Our original artwork is licensed CC BY-SA 4.0.

App names and logos belong to their owners. This project is not affiliated with or endorsed by them.
