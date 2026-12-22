# Generate an OKF datamodel

The `sw_okf_generator` module uses `okf_datamodel_generator` to produce an
Open Knowledge Format (OKF) bundle describing the user collections of open
Smallworld datasets. It reads dictionary metadata; it does not scan records.

## Prerequisites

- Make the `sw_ai_dev_prd` product available to the target Smallworld
  installation. The generator module requires `sw_okf`, which requires
  `sw_markdown` and its Java bundle. If the Markdown bundle is not already
  available, follow the [Markdown build instructions](markdown.md#building-the-java-product).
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

Open `index.md` in the output directory. It links to one concept per dataset
and user collection, using filenames based on the dataset and collection names.
Each concept contains the record exemplar's ancestry and a table with:

- Internal and external field names.
- Field category and type details.
- Related collection names for non-text joins, limited to six followed by
  `...` when there are more.

The generator omits internal and other technical fields. The bundle is
therefore a **filtered snapshot**, not a complete physical schema. For the
specific filtering rules, type details and output limitations, see the
[datamodel generator reference](okf.md#datamodel-generator).

## Re-running and sharing

Generate again into a different, new directory; the generator does not
overwrite an existing bundle. It assumes exclusive access to an ordinary
destination path and does not support symbolic links or Windows junctions.
An error can leave a partial output tree. Review it before deciding how to
clean it up or retry.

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

## Wiring OKF in the Github Copilot
[Wiring](./okf_wiring.md)