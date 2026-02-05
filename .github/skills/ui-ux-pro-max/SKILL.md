---
name: ui-ux-pro-max
description:   Comprehensive UI/UX workflow powered by a searchable design database and a Python search script.  Use this skill when you need to design, implement, review, or improve UI/UX, generate a complete design system  (style + color + typography + layout + effects), or apply stack-specific guidelines (default: html-tailwind).
---

# UI/UX Pro Max

A practical workflow for producing consistent, professional UI/UX decisions (and implementation hints) by querying a curated dataset.

## Prerequisites

- Python 3 installed (Windows/macOS/Linux)

## Primary Workflow

1. **Analyze requirements**
    - Product type (SaaS / e-commerce / dashboard / landing / mobile)
    - Industry domain (healthcare / fintech / education / etc.)
    - Style keywords (minimal / playful / professional / elegant / dark mode)
    - Target stack (if not specified: `html-tailwind`)

2. **Generate a full design system (required starting point)**

    Run from repo root:

    ```bash
    python .github/skills/ui-ux-pro-max/scripts/search.py "<product> <industry> <keywords>" --design-system -p "<Project Name>"
    ```

````

Optional:

- Persist Master + page overrides:

    ```bash
    python .github/skills/ui-ux-pro-max/scripts/search.py "<query>" --design-system --persist -p "<Project Name>" --page "<page>"
    ```

3. **Do focused lookups as needed**

    Domain search:

    ```bash
    python .github/skills/ui-ux-pro-max/scripts/search.py "<keyword>" --domain <domain> -n <max_results>
    ```

    Stack guidelines (defaults to `html-tailwind` if user didn’t specify a stack):

    ```bash
    python .github/skills/ui-ux-pro-max/scripts/search.py "<keyword>" --stack html-tailwind
    ```

## Domains and Stacks

- Domains: `style`, `prompt`, `color`, `chart`, `landing`, `product`, `ux`, `typography`
- Stacks: `html-tailwind`, `react`, `nextjs`

## Output Expectations

- Prefer concrete, implementable recommendations: layout, spacing, typography pairings, palette choices, component patterns, and UX do/don’t.
- Use anti-patterns to avoid common “unprofessional UI” issues (e.g., emoji as icons, unstable hover states, low-contrast text).

```

````
