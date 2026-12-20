---
name: sw-data-dictionary
description: Investigate and explain Smallworld application datasets, collections, records, fields, data dictionary descriptors, relationships, views, and geometry using the target application's model and runtime.
---

# Smallworld data dictionary

Use this skill to understand or report the structure and behaviour of a Smallworld application's data. The supplied reference material describes Core Spatial Technology 5.3 and later; verify release-specific APIs and behaviour in the target installation. For Magik implementation or tests, also follow the relevant Magik development or MUnit skill.

## Investigation workflow

1. Establish the application, environment, database, dataset, alternative/version and requested collection or business concept. Find how the application opens and names its datasets; do not assume that a filesystem name, product name and runtime dataset name are interchangeable. Resolve the actual dataset and its database view through the application's established code or an existing session. A database's `dataset(name)` and a view's `collections[name]` occur in Core, but the correct entry point depends on the application.
2. Locate the collection by its internal symbol in the correct dataset/view. When enumerating user-facing collections, iterate `dataset.user_tables()` rather than `dataset.collections.elements()`: the latter includes internal collections not intended for direct user or developer access. `user_tables()` is an iterator, so consume it with `_for ... _over`; check its availability and behavior in the target implementation. It is not a substitute for authorization checks. Check for an absent result before inspecting a named collection: it may be unavailable because of configuration, loading, permissions, a missing underlying table or the selected alternative, not because the model never defines it. Distinguish the internal name from the external, potentially translated display name.
3. Determine whether the collection is native datastore, a select, a view, external, or another implementation such as a universal dataset collection. Trace its source, descriptor and model definition as appropriate. A database view groups collections; a view collection is a collection derived from other collections. These are different concepts.
4. Inspect the collection descriptor and its fields, keys, joins and relevant record behaviour. For view fields, follow aliases and source fields to the underlying collections and check any selection predicate. For application-visible properties, check ACE and user configuration as well as dictionary metadata. Consult the Class Browser and target source when a descriptor or method varies by implementation.
5. Corroborate runtime observations with the Case Tool/model configuration, datastore setup and relevant application code. If runtime access is unavailable, inspect those sources without claiming that the live dataset or its values were verified. Never invent dataset names, fields, relations, record counts or business meanings.

## Read-only metadata inspection

Starting with a verified collection `col` in the intended session, useful documented inspection expressions include:

```magik
col.descriptor
col.all_fields
col.physical_fields
col.key_fields
col.field(:field_name)
col.describe_fields()
```

Replace `:field_name` with an observed internal field name. `descriptor` is also available on records; a record's `source_collection` and `source_view` identify its context. `describe_fields()` is a diagnostic display, while `field()` returns a descriptor and its `type` provides field-type information for applicable field classes. On native collections, `describe_phys_fields()` and `describe_triggers()` can provide further diagnostic information. Check method availability in the actual implementation; do not assume a sample record exists or retrieve data unnecessarily.

For each relevant collection, identify its kind, internal and display names, dataset/view, record exemplar, ordered key fields, physical fields, other fields and joins. For each relevant field, record its internal and display names, descriptor kind, type and size where applicable, key/geometry/join status, source for view fields, and evidence for business meaning. Where needed investigate enumerators, active domains, mandatory status, defaults, generators, triggers and validators; distinguish actual stored values from display translations. Check the descriptor and implementation before relying on a property.

- A physical field represents stored data or a physical field exposed by a view; a derived field computes a value and is not writable. Join fields navigate relationships; geometry fields describe RWO geometry. A view field wraps a source field and is not necessarily stored by the view itself.
- `all_fields` is not the same as `physical_fields`, key fields or visible fields. Visibility lists can include logical fields and omit physical fields. Use the actual ordered `key_fields` and `physical_fields`, not assumed positions. An external collection may reorder physical fields to accommodate its keys.
- A field type can describe a Magik value class, storage type, vector size, enumerator and domains. An enumerator may map stored values to labels; a domain restricts acceptable values and may depend on the record. Do not equate an external label with the stored value.
- ACE object properties can override dictionary visibility and defaults for an application or user. Where the application uses ACE, investigate its `table_visible_field_names()`, `table_visible_fields()` and `field_default_value()` behaviour rather than presenting raw dictionary properties as the effective UI.

## Field categories and types

- Inspect descriptor predicates such as `is_geometry?`, `is_join?`,
  `is_derived?`, `is_physical?` and `is_view?` rather than inferring a field's
  category from its name. For reports using an `alpha` category, distinguish it
  from geometry and joins first: alpha can include numeric and other
  non-geometry attributes, not just text. Treat that label as a reporting
  convention, not a native descriptor class.
- For applicable physical and derived descriptors, `field.type` can be
  `_unset`. Otherwise, a `sw_field_type`'s `class` returns an exemplar of the
  value class; `field.type.class.class_name` gives its Magik class name when
  both are available. For enumerated fields, `class` uses the enumerator's
  domain class, which can differ from the storage class. Do not present it as
  the datastore type without checking the actual storage metadata.
- A field type's `is_string?` identifies character-string vector types, and
  `size` gives the logical vector size; an unspecified size can be `_unset`.
  This is not the same as storage-oriented `internal_size`. Preserve unknown
  types or lengths as unknown rather than inventing a value. Other field types
  need not be strings or the particular integer and float examples.
- In the inspected Core implementation, a `dd_view_field`'s `type` comes
  from `remote_fd`. Its `is_physical?` indicates membership in its owner's
  ordered fields, and `is_derived?` is true for a derived source only when
  that view field is not nominally physical. Follow the source descriptor
  when its actual origin matters; do not conclude that a nominally physical
  view field is independently stored. A missing source must be reported.
- Geometry descriptors expose `geom_category`, such as area, linear or point,
  where supported. It is separate from an ordinary field value class. Geometry
  view fields in the inspected Core implementation can delegate unimplemented
  field-like properties to `remote_fd`. Check for missing metadata and
  implementation differences.

## Relationships and views

Inspect the actual join definition in both directions: source and target collections, field conditions, reverse join, cardinality, and whether navigation returns one record or a collection. A join that fully specifies the target key can define a single result; the reverse direction can have different cardinality. Do not infer uniqueness from a field name. Check indices and query plans or observed behaviour before asserting performance.

- For join-field output, inspect `result_flavour` where supported: the inspected
  Core implementation returns `:record` or `:text` for single results,
  `:records` or `:fields` for multiple results, and may return `_unset` when
  joins cannot be resolved. `simple_result?` reports whether the result is
  simple, but also returns `_false` for an unresolved flavour; check the
  flavour first rather than misreporting an unknown join as multiple.
  `heterogeneous?` describes whether targets are heterogeneous, but the Core
  backstop can return `_false` when there is no ultimate join. Do not infer
  homogeneous targets from that result when metadata is unresolved or the
  property does not apply. View join descriptors delegate these properties to
  their source in the inspected Core implementation.
- A join field with `join_type _is :text` is a text-storage mechanism, not a
  relationship to document as a single or multiple target. It can be treated
  as alpha-like unbounded text for a user-facing datamodel report while
  identifying its underlying text-join implementation. Unbounded means no
  declared field-length limit, not infinite physical storage. Detect this
  using `join_type`, not merely `result_flavour`: a text-valued result alone
  does not establish that it is a text-storage join. Where applicable,
  `dd_join_field.text_result_type(view)` reports the underlying physical text
  type; it is not the same as the Magik value class. Check the descriptor and
  view implementation before using it.

View collections combine source collections, joins, projections and optionally a predicate. Named dictionary views persist as definitions; temporary views created by relational operations exist only while referenced. A view field can be renamed, and the same source table can occur under multiple aliases. Trace each field to its source rather than assuming it is stored in the view.

Do not assume that a view or every field in it is writable. The documented native view rules involve the base table's complete key, join cardinalities and which source table owns each field; other restrictions, including non-equality joins, can apply. Verify the actual view and operation. Homogeneous joins can build view collections; heterogeneous join fields can be exposed by views, but heterogeneous joins cannot themselves join the constituent tables of the documented view collections.

External collections reflect external database tables. Confirm the connection and schema, key definition, null handling, permissions and external constraints. SQL NULL maps to unset in the documented external interface, and external database triggers and validators are not necessarily available through the Smallworld dictionary. A missing or unsuitable external key can limit collection behaviour.

## Geometry, queries, and safety

For an RWO, investigate its RWO type/code, `rwo_id`, geometry field names and application codes, geometry types and any manifold/topology rules. Dataless RWOs use `rwo_id` as their key; do not generalize that to all RWOs. A view can expose geometry from underlying RWOs. Verify the actual model and dataset before making claims about connectivity.

Prefer metadata and targeted, bounded, read-only queries when evidence from records is required. `select()` with a suitable predicate can use available indices, but optimization is not guaranteed. Unset values need explicit null tests; a non-equality test does not automatically include unset values. Avoid unbounded scans, expensive `size` calls on views or external collections, and exposing sensitive record values.

Do not alter dictionary tables, dataset contents or version state while investigating. Use supported Case Tool and application workflows for requested model changes; treat schema changes, cache refresh, and version operations as separate, potentially disruptive actions requiring appropriate authorization. Triggers, validators, generators and ACE configuration can affect actual update behaviour; metadata alone does not establish that an operation is safe.

## Report and validate

Report the dataset/view and alternative examined, collection kind and names, key fields, relevant field types and origins, joins/cardinality, and any geometry or effective UI properties needed for the question. Cite the actual model files, source locations or observed session metadata for each conclusion. Clearly distinguish documented behaviour, model declarations, runtime observations and inference. State inaccessible datasets, missing permissions, unknown properties and any validation not performed.

## Reference material

Consult the target installation's *Data dictionary and application development* and *Data dictionary overview*, especially the articles on what the dictionary does, collections, fields of records, record behaviour, joins, view collections, external databases and collections, predicates, and RWO definitions. Use its Class Browser and local application model for implementation-specific details.
