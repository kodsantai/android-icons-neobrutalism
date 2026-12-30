# Arcticons, vendored

A pinned copy of the line icons and the app mapping from [Arcticons](https://github.com/Arcticons-Team/Arcticons).
The generator reads it: Arcticons icons come first, Lawnicons fills the gaps (see `tools/icons/README.md`).

| File | What | Licence |
|---|---|---|
| `glyphs.zip` | `icons/black/*.svg`, flat, sorted, fixed timestamps (16,007 files) | CC BY-SA 4.0, `LICENSE-CC-BY-SA-4.0.txt` |
| `appfilter.xml` | `app/src/main/res/xml/appfilter.xml`, the component to drawable mapping | GPL-3.0, `LICENSE-GPL-3.0.txt` |
| `UPSTREAM_COMMIT` | The full commit sha everything above comes from | n/a |
| `LICENSE-GPL-3.0.txt` | Upstream `LICENSE` at that commit, verbatim | n/a |
| `LICENSE-CC-BY-SA-4.0.txt` | Official legal code from creativecommons.org. Upstream says its icons are CC BY-SA 4.0 but doesn't ship the text. | n/a |

## Update

```bash
gh api repos/Arcticons-Team/Arcticons/commits/<short sha> --jq .sha   # the script needs the full sha
python3 tools/icons/update_upstream.py <40-character sha>
```

The script does a blobless, sparse, depth-1 fetch of only `icons/black`, the appfilter and `LICENSE` into a temporary
folder, so the 4 GB upstream repository is never cloned. It needs only git and the Python standard library. The zip is
reproducible: the same sha always gives the same bytes. Review the diff of `appfilter.xml` and commit the result with
the new `UPSTREAM_COMMIT`.

Nothing in this folder is packaged in the app. The generated icons are, and the app credits Arcticons under Settings, Licences.
