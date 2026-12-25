# sw-ai-dev
Support for AI software development in Smallworld Magik
Though general applicable, this repo is developed with and tested in Github Coplit.


# Skills
To inform your agent about skills required for Smallworld magik development, add the .github\skills to the appropriate folder in your repo so the agent can pickup the skills.

# Markdown
The Smallworld module sw_markdown provides tools to read and write markdown files. [Markdown](docs/markdown.md)

# MCP
The `sw_mcp` module provides a local MCP server scaffold started from Magik.
[MCP setup and limitations](docs/mcp.md)

# OKF
The sw_okf module builds concept documents and bundle trees. [OKF](docs/okf.md)

# OKF generation
The `sw_okf_generator` module includes `okf_datamodel_generator` for dataset
schemas, `okf_condition_generator` for the current application's condition
taxonomy, and `okf_method_generator` for locally defined methods.
[Datamodel generator](docs/okf_datamodel_generator.md) · [Condition generator](docs/okf_condition_generator.md) · [Method generator](docs/okf_method_generator.md)
