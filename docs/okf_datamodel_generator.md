# Generate an OKF datamodel

The `sw_okf_generator` module uses `okf_datamodel_generator` to produce an
Open Knowledge Format (OKF) bundle describing the user collections of open
Smallworld datasets. It reads dictionary metadata; it does not scan records.

## Prerequisites

- Make the `sw_ai_dev_prd` product available to the target Smallworld
  installation. The generator module requires `sw_okf` and `method_finder`;
  `sw_okf` requires `sw_markdown` and its Java bundle. If the Markdown bundle
  is not already available, follow the [Markdown build instructions](markdown.md#building-the-java-product).
- Start the target application and open the datasets to document. Use their
  internal dataset names, not necessarily their displayed names.
- Choose a destination whose parent exists and where the session can write.
  The destination directory itself must **not** exist.

## Load the module

Register the product using your installation's normal product setup, if it is
not already registered. For example, replace the path below with the actual
product directory:

```magik
smallworld_product.add_product("C:\path\to\sw_ai_dev_prd")
$
sw_module_manager.load_module(:sw_okf_generator)
$
```

Module Manager loads the required modules when they are available. The module
is named `sw_okf_generator`; `okf_datamodel_generator` is its generator
exemplar.

## Run the generator

In the application session, supply a non-empty collection of distinct dataset
symbols and the new output directory:

```magik
okf_datamodel_generator.new({:electricity}, "C:\temp\electricity-datamodel").generate()
$
```

Replace `:electricity` with an open dataset's actual name and select an
appropriate path. To include more than one dataset, pass their names together,
for example `{:electricity, :gas}`. Those names are examples and must exist in
the target application. `generate()` returns `_unset` after writing the bundle.

Datasets are resolved using `gis_program_manager.cached_dataset()`, which
checks the current context and can fall back to the central cache. If multiple
datasets share a name, select the appropriate application context before
running. A missing dataset or invalid input raises an error.

## Inspect the output

Open `index.md` in the output directory. The generator omits internal and other
technical fields, so the bundle is a **filtered snapshot**, not a complete
physical schema.

The root index links to one concept per dataset/user collection pair, using
`user_tables()` to exclude internal collections. Each concept includes the
collection's record exemplar ancestry, captured from `print_ancestry()` in a
fenced block before its field table. A missing record exemplar raises an error.
The table contains internal and external field names and field categories:
`geometry`, `join`, `derived`, or `alpha` (physical non-geometry attributes,
including numeric fields, and text joins). The `Type details` column gives the
Magik value-class name for alpha and derived fields, with the length in
parentheses for character strings; join result cardinality and homogeneity; or
the geometry category. Text joins instead report `text (unbounded; text join)`:
unbounded means no declared field-length limit, not infinite storage. Unavailable details
are shown as `unknown`, including an unspecified string length. The `Relation`
column lists the internal names of collections returned by a non-text join,
sorted and separated by commas. If there are more than six, only the first six
are shown, followed by `...`. It is empty for other fields. If the target
collections cannot be resolved, the column shows `unknown`. Non-physical
view fields are classified by their source when needed; unsupported categories
raise an error. Names and fields are sorted for deterministic output. Filenames
combine the dataset and collection names, removing characters unsupported by
the OKF writer before system filename validation. Case-insensitive collisions
raise an error.

The field table omits names containing `!`, `meatball`, `rwo_id`, text-join
storage keys, and non-primary source keys used by equality joins in simple
follow fields or single-result first-stage joins, including heterogeneous-join
table identifiers. Primary keys used by
ordinary joins are retained; text-join storage keys are omitted even if they
are primary keys. Geometry fields mapped to by another field are omitted
unless they are themselves mapping fields. View fields are checked against
their source descriptors. Missing join or geometry-mapping metadata needed
for filtering raises an error rather than silently including a field.
Concepts include
the dataset and collection in their descriptions, a source scope and generated
timestamp. The generator assumes exclusive access to an ordinary destination
path. It does not handle concurrent writers or detect symbolic links or
Windows junctions. The destination must not already exist, and a failure can
leave a partial tree.

Field selection and metadata extraction are handled by the internal
`okf_datamodel_field_collector`; the generator builds the bundle and concepts.

## Re-running and sharing

Generate again into a different, new directory; the generator does not
overwrite an existing bundle. Review a partial output tree before deciding how
to clean it up or retry.

If the schema is approved for sharing, copy the complete bundle, including
`index.md` and the linked concept files, into the development repository.
Keep their relative paths intact and record the source application, dataset,
environment and generation date. In Copilot Chat, attach the index and
relevant concepts, or explicitly ask the agent to read them; their presence in
the repository alone does not guarantee they are included in a request.
Regenerate and review the bundle when the datamodel changes.

## Troubleshooting

- **Dataset is not available:** check the internal symbol, that the dataset is
  open, and the active application context.
- **Destination already exists:** choose a new directory. Do not rely on the
  generator to replace an older bundle.
- **Filename collision:** dataset and collection names are sanitized for
  filenames, and collisions are checked case-insensitively. Inspect the
  reported filename and corresponding names before changing the selection.
- **Missing metadata or join:** inspect the reported collection or field in
  the target application's dictionary. The generator reports missing required
  metadata rather than treating the resulting documentation as complete.

## Wiring OKF in GitHub Copilot

See [Wiring](./okf_wiring.md).
