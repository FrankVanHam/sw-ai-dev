# Condition generator

Load `sw_okf_generator` in the application session. It requires `sw_okf`,
`method_finder`, and the `sw_markdown` Java bundle.

`okf_condition_generator` builds an OKF bundle from the conditions registered
in the current application. Supply a destination directory that does not
already exist:

```magik
okf_condition_generator.new("C:\temp\conditions-okf").generate()
```

The bundle contains `errors.md`, `warnings.md`, and `information.md`, each
with a table of condition name, direct parent, associated data elements, and
reported message text. Rows are sorted by condition name within each concept;
the order does not imply taxonomy hierarchy. System-category conditions are
included in the errors concept so that every registered condition appears in
the bundle.

Message arguments are represented by named placeholders such as `{value}`;
reports that use custom reporter procedures are evaluated with representative
placeholder values. Message line breaks are flattened to spaces so each report
remains in one Markdown table cell. Localized messages reflect the active
language and loaded message resources at generation time.

The caller must ensure exclusive access to the destination. Errors propagate
and can leave a partial output tree.

## Condition generator tests

Load `sw_okf_generator_test` and select `okf_condition_generator_test` in
MUnit for the small fixture test. Select `okf_condition_full_test` separately
to check the complete current condition registry. The full test has a `slow`
metadata topic, but a broader test selection can still include it.

