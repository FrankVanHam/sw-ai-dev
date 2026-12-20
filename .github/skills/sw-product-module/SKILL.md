---
name: sw-product-module
description: Create, modify, investigate, and validate GE Smallworld Magik products and modules, including product.def, module.def, dependencies, load lists, resources, customisation, packages, application modules, and image modules.
---

# Smallworld products and modules

Use this skill when working on the structure or loading of Smallworld products and modules. This guidance is based on Core Spatial Technology 5.3 and later; check the target installation and nearby code for release-specific behavior.

## Identify the right scope

1. Find the relevant `product.def`, `module.def`, load lists, resource directories, and callers before changing anything. A product is a delivery/installation unit; a module is a reusable unit of functionality and resources; an application is user- or program-facing functionality assembled from modules.
2. Read the actual product type and surrounding structure. Layered products supply modules independently of other products. Customisation products can add new modules and override resources of existing modules. `config_product` is also a valid product type; follow the existing configuration product and installation conventions rather than assuming it behaves like a layered or customisation product.
3. Trace module requirements to the application or image module that loads the feature and confirm the owning product is available in the target session. A directory existing on disk does not imply its product is registered or its modules are loaded.
4. Preserve established local patterns, versions, package names, source order, localization, startup behavior, and dependencies. Do not edit a supplied lower product to achieve a resource override when a customisation product is appropriate.

## Product definitions and discovery

A product root normally has a `product.def`; its first line gives the name and one of `layered_product`, `config_product`, or `customisation_product`. A definition may include `version`, `title`, `description`, and a `requires` block. Each block ends with `end`. A layered product's product-level `requires` names other products; the documented installation requires those dependencies to exist in its `LAYERED_PRODUCTS` registry. Module-level `requires` instead names modules. Do not interchange them.

To create or change a product, start from the nearest product of the same type. Check how the installation registers its root and versions. `smallworld_product.add_product(:product_name)` resolves a symbolic name using `PRODUCT_NAME_DIR` and then the installation's `LAYERED_PRODUCTS` file; an existing session can be inspected with `smallworld_product.products` or `smallworld_product.product(:product_name)`. A version can be requested through a qualifiers property list when the installation supports it. Do not assume a product is available merely because it appears in the source tree.

Products can contain nested product roots, so find the *nearest* relevant `product.def` and inspect the parent and deployment setup rather than treating every directory named `modules` as a product or assuming a nested product is automatically registered.

## Module creation and editing

1. Choose the appropriate product and neighboring module as a template. For an ordinary module, use a distinct module directory with `module.def`, load lists, source, and only the resources it needs. Keep module naming and placement consistent with its product.
2. Follow the target installation's definition format and version conventions: a common first line is `<module_name> <version>`. Add a `description` block and a `requires` block listing actual module dependencies, ending each block with `end`. Consult analogous definitions for other directives; in particular, preserve and investigate existing `requires_datamodel` entries rather than assuming they are ordinary module dependencies.
3. Follow neighboring load-list conventions. For example, a module's root `load_list.txt` may include `source/`, while `source/load_list.txt` lists Magik source names without their extensions. Check the actual target module's conventions; do not infer that creating a source file alone loads it.
4. Add direct dependencies where the module uses another module's functionality. Preserve meaningful ordering, avoid cycles, and verify that dependency modules are available from products in the target session. Trace the requirements chain from the image or application module; add the new module at the appropriate integration point, not arbitrarily to every module.
5. Put module resources under the appropriate `resources/<language>/...` or `resources/base/...` area. Preserve resource paths and add corresponding translations where the existing feature requires them. Check for generated or compiled message artifacts and use the project's established build process rather than manually inventing them.

For example, a feature's GUI module might require its engine module, which in turn requires its datamodel module; an application or image module can then require the GUI. Trace the actual dependency chain and follow the target code's package convention rather than imposing a new package.

## Automated test modules

Follow [magik-munit-development](../magik-munit-development/SKILL.md) for test
module placement, test dependencies and metadata, discovery, and execution.
This skill covers only the general product/module mechanics used by those
test modules; do not maintain a separate MUnit workflow here.

## Customisation and resource precedence

For a customisation product, module directories are direct children of the product root and their names match the relevant module names; do not insert an extra `modules` directory. A resource-only customisation module supplements an existing module and does not require `module.def`; if present, its definition is used for Module Manager display. A customisation product can also contain complete new loadable modules, which need the normal implementation and loading structure. The special personal `user_custom` product can omit `product.def` and is primarily a development aid, not a production deployment strategy.

For a named module, Smallworld searches matching module resources in customisation products before those of the owning layered product. For shared resources it searches customisation products' shared areas before layered products' shared areas. Within each group, more recently added products take precedence; within a resource area the current language directories are checked before `base`. Thus an override can affect every user of that customisation product. Check the exact module name, relative resource path, language, product registration, and search order before diagnosing a missing or unexpected resource. Application configuration has additional special facilities: verify its actual lookup path before assuming an ordinary override applies.

## Applications, images, and packages

- An application module typically requires functional/plugin modules, supplies registration code such as `register.magik`, and provides application configuration and messages. Registration associates a name with an implementing class; for the `application` class, provide an appropriate `:resource_module_name`. Follow the existing application module instead of inventing registration keys.
- An image module defines the session's required modules, applications, database and startup behavior. Its `session_startup.magik` is conventional, not a requirement that every image module contains a file with that name. Application definitions may be overridden for the session. For an interactive application-framework session, configure the appropriate startup procedure, including `start_application_manager` when needed. Do not change database or startup configuration unless the request calls for it.
- Magik packages control global-name visibility and avoid collisions; they are not intended to provide a separate namespace for each module. A `_package` statement affects its source file, so explicitly follow existing delivered-code practice. A child package can see parent globals unless they are shadowed; use a qualifier when needed. The documentation states that a qualified global name is limited to 32 characters. Do not use debug-only package/global deletion as a production fix.

## Validate and report

- Check definitions, referenced module/product names, versions, `end` delimiters, load-list entries, source paths, resources, and language variants against the actual files. Check new names for collisions and trace transitive dependencies to a session entry point.
- Where a compatible Smallworld environment is available, add the product using its established installation mechanism, load the affected module with the Module Manager (for example `sw_module_manager.load_module(:module_name)`), and exercise the relevant application, resource lookup, or session startup. Use existing build and test workflows; do not assume loading alone validates the UI, data model, or deployed configuration.
- If Smallworld or required products/data are unavailable, explicitly report which static checks succeeded and what runtime validation remains. Never claim a module or application was loaded without observing it.

## Source documents

For further details and release-specific nuances, consult the Smallworld documentation available for the target installation: *Using software modules and products*, *Software modules in application development and customisation*, *Layered products*, *Customisation products*, *Product and module structure*, and *Use of packages in Smallworld products*.
