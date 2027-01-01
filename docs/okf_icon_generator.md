# Icon generator

Load `okf_generator` in the application and generate a new bundle:

```magik
okf_icon_generator.new("C:\temp\icons-okf").generate()
```

The destination must not already exist. The generator enumerates the defined
modules of registered products, including modules that are not loaded. It
inspects image files directly under each module's
`resources/<language>/icons` and `resources/<language>/bitmaps` directories.
Supported extensions are PNG, GIF, BMP, ICO, SVG, JPG, JPEG, and XPM.
Other resource locations and nested directories are not searched. Enumeration
errors are reported rather than silently omitted. Bundle writing has the
ownership and symbolic-link restrictions described in [OKF support](okf.md).

Start at `index.md`. Product and module index descriptions retain their
registered names and descriptions. Each discovered file has its own concept,
even when another module, language, or resource directory contains a file with
the same name. The concept records the product, module, language, resource
type and full path. The file remains in its original location; it is not
copied into the bundle.

For a request such as “save icon”, open `terms/terms-S.md` and search for
`SAVE`. The index splits filename words at punctuation, underscores and
lower-to-upper case transitions; for example, `SaveAs.png` yields `SAVE`
and `AS`. Each result links to its resource concept. Search the product and
module descriptions for broader context, such as a functionality name.

Filename words are **search hints**, not verified meanings. Product, module
and filename metadata do not establish which action or dialog uses an icon,
which resource is active after customisation, or which candidate is preferred.
Ask for more evidence or inspect the running application when an exact visual
or dialog match is required. Icons with names that do not contain a useful
search word may require browsing the product/module indexes. The generator
does not identify visual duplicates or infer disabled-state relationships.
