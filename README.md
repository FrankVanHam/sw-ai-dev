# sw-ai-dev
Support for AI software development in Smallworld Magik
Though general applicable, this repo is developed with and tested in Github Coplit.


# Skills
To inform your agent about skills required for Smallworld magik development, add the .github\skills to the appropriate folder in your repo so the agent can pickup the skills. This will make your agent wise in the way of Smallworld magik:
* magik development
* magik conditions
* magk-java interoperability
* magik reflection
* etc!!!

# MCP
The `mcp` module provides a local MCP server started from Magik.
It provides some powerfull tools for the Smallworld developer that works with an AI agent:
* run unit tests to validate test cases
* load modules to validate correct syntax
* remove exemplars to make sure new definitions of exemplars are reloaded.
* load arbitrairy magik code      
* browse loaded exemplars and methods, including inherited methods and comments

[Read the MCP setup documentation](docs/mcp.md)

# OKF (Open Knowledge Format)
The okf module builds concept documents and bundle trees.    

[Read the OKF documentation](docs/okf.md)

# OKF generation
The `okf_generator` module includes:
- `okf_datamodel_generator` to create an OKF bundle for your Smallworld datasets so the AI agent understands your datamodel.  

[Read the Datamodel generator documentation](docs/okf_datamodel_generator.md)

- `okf_condition_generator` to create an OKF bundle for all conditions in you application so the AI agent understand what conditions to raise under mtching circumstancces.   

[Read the Condition generator documentation](docs/okf_condition_generator.md)

- `okf_method_generator` to create an OKF bundle for all methods and all classes in you application. This will inform the AI agent which methods are available for software developer without browsers though all directories of the source.   

[Read the Method generator documentation](docs/okf_method_generator.md)

- `okf_icon_generator` creates a searchable inventory of registered modules'
  icon resources, using filenames and product/module metadata.

[Read the Icon generator documentation](docs/okf_icon_generator.md)

# Markdown
The Smallworld module markdown provides tools to read and write markdown files.   

[Markdown](docs/markdown.md)

## building the Java product

Explains how to build and package the Java interop bundles that let Magik call the Azure Java SDKs.

[Read the building the Java product documentation](docs/building-java.md)