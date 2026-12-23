---
name: magik-condition
description: Define, raise, handle, report, and diagnose GE Smallworld Magik conditions using the condition taxonomy, _handling clusters, _try, and application handlers.
---

# Magik conditions

Use this skill when designing or changing condition definitions, condition
raises, handlers, or condition reporting in GE Smallworld Magik. The guidance
targets Core Spatial Technology 5.3 and later; inspect the target release and
the application's existing condition conventions before relying on an API or
default handler.

Follow [magik-development](../magik-development/SKILL.md) for Magik syntax,
resource safety, localization, and coding conventions. Follow
[sw-message-translation](../sw-message-translation/SKILL.md) when changing
localized condition messages, and [sw-product-module](../sw-product-module/SKILL.md)
for condition source placement and module load order.

## Design and inspect the taxonomy

- A condition is a named object in one global condition-name space. It must be
  defined before it can be raised. Conditions form a single-inheritance
  taxonomy; handlers registered for an ancestor also match its descendants.
- Choose an existing parent that expresses the intended category and handling
  behavior. The principal categories are `:error`, `:warning`, and
  `:information`; `:user_error` is a child of `:error` for expected errors
  caused by user input. Prefer an existing specialized parent such as
  `:filesystem_error` when appropriate. Do not parent application errors
  directly to an unrelated condition merely to reuse its message.
- Group an application's conditions under a meaningful subsystem condition
  when the group will be inspected or handled together. Keep the hierarchy
  shallow and specific.
- Inspect existing names, ancestry, and associated data before adding or
  handling a condition. Useful APIs include
  `condition.print_hierarchy(name, _true)`,
  `condition.taxonomy_for(name)`,
  `condition.print_taxonomy_for(name)`,
  `condition.print_arguments_for(name)`,
  `condition.condition_apropos(partial_key)`, and
  `condition.condition_exists?(name)`.
- Define application conditions in source that loads before code which raises
  them. Do not remove conditions owned by another module or product.

## Define and report conditions

Use `condition.define_condition()` to declare a name, existing parent,
associated-data names, optional reporter, and optional message-group accessor:

```magik
condition.define_condition(
    :asset_file_invalid,
    :user_error,
    {:filename, :reason},
    _unset,
    :asset_import)
```

- Associated data names are symbols. They are condition-specific and are not
  inherited from the parent. Define all data a child condition needs itself.
- Raise a condition with named data/value pairs. Supply the data names and
  values expected by that condition; pairs can be given in any order.

  ```magik
  condition.raise(
      :asset_file_invalid,
      :filename, filename,
      :reason, reason)
  ```

- Prefer a message group and stable message identifier for user-visible
  reports. Avoid hard-coded reporter strings in released code because they
  cannot be localized. The optional message accessor selects a message group;
  when omitted, the condition system derives the group from the current module
  or uses its default condition messages.
- A procedure reporter receives the output stream, a vector of associated
  data values in definition order, and the condition. It should write a
  suitable report without adding a trailing newline. Use the condition
  message APIs when the reporter needs localized text.
- Use `condition.remove_condition(name, _optional recursively?)` only to
  clean up a condition that the current code defined incorrectly. Removal is
  normally limited to leaf conditions.
- A condition can be created without being raised using
  `condition.new(name, keyword_args)`; calling the resulting condition raises
  it. Do this only when delayed raising is required.

## Select the right category and raise point

- Raise `:error` for failures that indicate the operation cannot proceed,
  including unexpected program failures. It is non-continuable.
- Raise `:user_error` for expected invalid user input or other user-caused
  failures. Use the application's established model/user-interface API when
  one exists; `model.user_error(message_id, _optional default_string,
  _gather args)` provides translated user errors through the model message
  accessor.
- Raise `:warning` when a problem has been corrected or the operation can
  meaningfully continue after handling. Raise `:information` for progress or
  notable events that do not indicate failure.
- Do not use conditions as ordinary return values or as replacements for
  routine branching. Raise at the point where the exceptional circumstance is
  detected, and keep recovery policy in a handler where the needed context
  exists.
- Default handlers exist, but their behavior depends on category and runtime:
  information may be ignored, warnings are commonly reported and continue,
  and errors are reported and abort. CLI, model, and application handlers can
  override these behaviors. Never assume a warning or information condition
  will be displayed.

## Handle with `_handling`

Use `_handling` when code needs a handler active around an operation and
normal execution may resume after a continuable condition:

```magik
_block
    _handling asset_file_invalid _with
    _proc(cond)
        cond.report_on(!error_output!)
        cond.continue_handling()
    _endproc

    import_asset_file(filename)
_endblock
```

- Put the complete group of `_handling` clauses at the beginning of the
  relevant scope body, before its ordinary statements. The handlers apply to
  that scope and form one handler cluster.
- A handler procedure receives the raised condition. Access its name and
  category with `name` and `category`, its taxonomy with `taxonomy`, and
  associated data by key, for example `cond[:filename]`. Use
  `report_on(stream)` for the standard report; `report_contents_on(stream)`
  runs the condition reporter, and `report_throw_proc()` reports before
  terminating handling.
- Handler selection searches the nearest cluster first. Within a cluster,
  clauses are considered in the order written, and the first matching
  condition or ancestor wins. Put specific conditions before their ancestors;
  otherwise the broad clause shadows the specific one.
- A handler may return to the raise point only for a continuable condition.
  Use `cond.continue_handling()` from an active handler to decline handling
  and search outer clusters. It is not valid after control has left the
  handler, including in a `_try` `_when` body.
- Use `!abort!()` when the handler must stop processing. Do not re-raise the
  same active condition object. If a handler raises another condition, it is
  handled by clusters outside the currently executing handler cluster; avoid
  recursive or success-shaped fallback behavior.
- `_handling _default` installs the standard handlers for the scope. A
  specific handler followed by `_handling error _with _default` can customize
  one error family while preserving default behavior for other errors.
- Keep handler procedures focused on policy: report or log, update progress,
  record rejected input, recover where safe, or pass an unhandled condition
  outward. Do not swallow errors merely to let the surrounding operation
  appear successful.

## Use `_try` for local recovery

Use `_try` when a particular condition has a local alternative or fallback:

```magik
_local input << _try _with cond
    text_input_stream.new_on_file(filename)
_when open_fail
    _unset
_endtry
```

- `_when` clauses match the named condition and its descendants. Put narrow
  cases before broad ancestors.
- The main body returns its normal result when no matching condition is
  raised. When a matching condition is raised, the body is abandoned and the
  matching `_when` body runs with that condition already handled. Execution
  does not resume at the original raise point.
- Therefore, use `_try` for conditions whose local recovery can be completed
  in the `_when` body. It is not a substitute for `_handling` when a warning
  or information condition must be handled and then allowed to continue at
  the original raise point.
- Do not call `continue_handling()` in `_when`. If a captured condition must
  be propagated or re-raised, check the exact API and semantics of the target
  release before implementing that path.
- Handle only conditions for which the fallback is valid. Do not catch a
  broad `:error` and return a plausible default that conceals unrelated
  failures.

## Application and background-process behavior

- `model.perform_safely(selector, _gather args)` establishes model-oriented
  handlers. Common behavior is to ignore information, show warnings and
  `user_error` in alerts, and report other errors with traceback options
  before aborting. Confirm the actual model and UI conventions before
  depending on these interactions.
- Model warning alerts can block until a user responds. For long-running,
  unattended, or background work, use an appropriate handler that logs
  warnings instead of requiring interaction. Include useful context such as
  time and condition report, and protect/close owned streams on every exit.
- Information conditions are useful for progress notifications because
  callers such as an editor can install handlers to update a progress bar or
  status display while command-line/default handling remains separate.
- Conditions and handler clusters are per-thread. A forked procedure does not
  inherit its parent's handlers; establish required handlers in the worker
  thread itself.
- Do not handle system conditions unless the target API explicitly documents
  that application behavior.

## Diagnose and validate

- Use condition taxonomy and argument-inspection methods before choosing a
  handler. For focused debugging, the runtime may provide
  `condition.traceback_on_raised_condition(name)`,
  `condition.traceback_on_raised_taxonomy(name)`,
  `condition.print_traceback_raisers()`, and
  `condition.clear_traceback_raisers(_optional type)`. These are diagnostic
  facilities; do not leave temporary traceback registration behind.
- Verify that every defined parent exists, condition names are unique, each
  raise supplies the required data, and each handler reads only data defined
  by that condition.
- Check handler scope, clause ordering, ancestor matches, whether the
  condition is continuable, and whether the intended default/model/UI handler
  is actually active.
- Check localized message identifiers, group registration, and module load
  order when reports use message resources. Follow the localization skill for
  resource validation.
- When a compatible runtime is available and execution is permitted, exercise
  normal, locally handled, propagated, and unhandled paths as relevant.
  Otherwise perform static checks and state clearly that runtime behavior was
  not verified. Do not infer successful handling from compilation alone.
