---
name: sw-message-translation
description: Externalize and translate Smallworld Magik user-facing text using message groups, module resources, message handlers, and language preferences.
---

# Smallworld message translation

Use this skill when creating, externalizing, translating, or investigating
user-facing Smallworld messages. The supplied references describe Core Spatial
Technology 5.3 and later; check the target release and application conventions.
Follow the Magik development and Smallworld product/module skills for code,
resource layout, and loading, and the MUnit skill for Magik tests.

Magik's term *message* also means a method invocation sent to an object. That
is a different concept from a localizable message resource. Do not translate
method selectors, identifiers, or other programmatic names.

## Externalization workflow

1. Identify the text's audience and owner. Externalize user-visible labels,
   prompts, status text, and error descriptions. Keep protocol values, internal
   identifiers, filenames, metadata keys, and other machine-readable values
   stable unless their specification explicitly calls for localization. Treat
   data-dictionary translations separately using the application's model tools.
2. Find the owning module, existing message group, resources, and callers.
   Reuse established groups and identifiers where their meanings match; a
   message identifier is unique within its group. A group can be supplied by
   multiple modules. Do not modify a supplied product when a customization
   resource is the appropriate way to override its text.
3. Give each distinct message a stable symbol and a complete translatable
   sentence or label. Replace concatenated fragments with a single message
   containing numbered parameters so translations can reorder them. Preserve
   the original condition type, error behavior, and application interaction.
   Supply the target languages requested by the user or already supported by
   the feature; never invent translations or claim missing ones are present.
4. Put the texts in message files for the owning module and retrieve them via
   the group's message handler, or through the existing `model` message API.
   Keep defaults and user-visible text out of production source code.
5. Check every resource, call site, substitution, module registration, and
   supported language. Compile and exercise the messages only when a suitable
   environment and permission are available; report unperformed checks.

## Message files and lookup

A message group's name, handler name, and `.msg` filename match. Module
resources use `resources/<language>/messages/<group>.msg`; for example, an
`asset_export` group might have these files:

`resources/en_gb/messages/asset_export.msg`:

```text
#% text_encoding = iso8859_1
:dataset_unavailable Dataset #1 is not open.
```

`resources/nl_nl/messages/asset_export.msg`:

```text
#% text_encoding = iso8859_1
:dataset_unavailable Dataset #1 is niet geopend.
```

Use the real module and group names instead of these illustrative names. The
first line declares the file encoding; ensure its bytes match and support the
translated characters. Comments belong before the first definition. Each
definition starts with a symbol and its text; text may span lines, and a line
starting with `:` begins the next definition. The language directory determines
the language. If an explicit language symbol is present in a definition, it
must match the directory or the definition is ignored.

Retrieve the example message with:

```magik
_local text << message_handler(:asset_export).human_string(
    :dataset_unavailable, _unset, dataset_name)
```

The `_unset` occupies the optional default-text position; the following values
are formatting arguments. Do not provide a hard-coded default in released
production code: it can hide missing resources and create inconsistent,
untranslatable text. Without a matching language resource, the message system
can return text based on the group and identifier; that is not proof of a
successful translation.

`text_for_message()` returns unformatted text, whereas `human_string()`
formats its arguments. `format_text_with()` formats an explicitly supplied
string and arguments. Models commonly provide `message()` and `user_error()`
through their `message_accessor`; check the actual class and accessor before
using those facilities.

## Parameters and message-group reuse

- `#1` through `#9` insert the corresponding argument using `write()`.
  `#h1` through `#h9` use `show_on()`. `#@1` through `#@9` treat the argument
  as another message identifier and resolve its text.
- `#n`, `#s`, `#t`, and `##` represent a newline, space, tab, and literal
  `#`, respectively. Each parameter format uses a single-digit index.
- Preserve the required format commands and argument meanings across all
  translations. Translators may reorder parameters; validate placeholders
  and argument counts rather than concatenating translated fragments.
- A group can use other groups through `set_uses_list()` or `add_uses()` in
  application code, for example
  `message_handler.new(:asset_export).set_uses_list({:gen_graphics})`.
  Follow the application's loading and initialization pattern and preserve
  existing uses; message-file usage definitions are not supported in the
  documented release. Verify precedence when modules define the same key.

## Languages, compilation, and overrides

`!current_languages!` is the session's ordered list of language symbols; lookup
tries them in order. `SW_LANGUAGE` initializes that list at startup. The
documented installation expects `en_gb` in the preference list as a fallback;
on Windows the environment variable uses semicolons between names, and on
Linux it uses colons. Verify the actual application's configuration and do not
silently change global session settings.

The module manager registers a loaded module's message resources. Source
`.msg` files are compiled to `.msgc`; automatic timestamp checks during module
loading cover the current languages. Files edited after loading, or resources
for newly selected languages, require appropriate compilation and cache
refresh before their text can be relied on. The documented options include
module-manager message compilation, `sw_module_manager.compile_messages()`,
and `message_handler.compile_message_file()`. Check the target API and
deployment workflow; do not hand-edit compiled files or assume that a source
file's presence proves it is available in a session. Production deployments
may ship compiled resources without source files.

For vendor resources, use a properly registered customization product with a
matching module and message-group path when an override is appropriate.
Customization resources can supplement or override the owning module's
resources. Module registration, load order, language fallback, and caching can
affect the selected definition; inspect the actual session rather than
assuming which text wins.

## Dates and times

Localized month and weekday names, date and time formats, and separators come
from the `date_time` message group in `core_resources`. Prefer the established
date/time APIs and locale configuration rather than constructing localized
strings manually. Their format templates have their own directives, including
`#X` and `#V` for date and time separators; preserve the target format syntax
and test both parsing and display. For multiple separator characters, the
documented behavior accepts each on input and uses the first on output.

`date_time_environ` caches some message-derived formats. Reassign
`!current_languages!` to a new vector when changing language; mutating an
existing element does not trigger its recache. `load_messages()` can explicitly
refresh its messages. Check application-specific `!date_time_environ!`
overrides and calendar/clock caches before diagnosing stale date text.

## Validation and diagnosis

- Statically verify message group names, resource paths, encoding declarations,
  unique identifiers, requested language coverage, format commands, and all
  call sites. Confirm module/product dependencies and loading paths; `.msg`
  files are resources, not entries to add to `module.def`.
- When runtime execution is permitted, compile the relevant languages and test
  the real message lookup and formatted values in at least the requested
  locales. Check fallback and a missing key, translated parameter ordering,
  and condition/UI behavior as applicable. Restore temporary language
  settings and do not alter a shared session without authorization.
- Investigate precedence with a handler's `modules_list`, `known_files()`,
  and `file_defining_message()`; `dump_messages()` can inspect a language.
  Distinguish source resources, compiled resources, cached text, and actual
  observed output. Do not claim a translation or module was loaded or tested
  without observing it.

## References

Consult the target installation's *Messages*, *Messages for date and time
formats*, and *Methods and messages* documentation, its Class Browser, and the
application's own resource and loading conventions. The last reference
describes method dispatch, not localization.
