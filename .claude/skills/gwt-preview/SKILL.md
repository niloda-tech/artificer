---
name: gwt-preview
description: Render GWT spec files as readable markdown previews. Use when the user asks to preview specs, render specs as markdown, or generate spec documentation.
argument-hint: "[optional-spec-name]"
---

# GWT Markdown Preview

Convert `.gwt` spec files from the `specs/` directory into readable markdown files.

## How to run

```bash
kotlin .claude/skills/gwt-preview/gwt-preview.main.kts $ARGUMENTS
```

Run the script above. It will find all `specs/*.gwt` files (filtered by `$ARGUMENTS` if provided), render each to `specs/preview/<basename>.md`, and print which files were generated.

Report the script output to the user.