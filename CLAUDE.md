# OpenScanner: working rules

## Code

- Reuse before writing. Look in `core/ui` and in the feature for something to extend first.
- No boilerplate. What two screens need lives in one shared place.
- Keep code maintainable, scalable and easy for a person to read.
- Functions, variables and types get names that state their purpose at a glance.
- No unnecessary KDoc or comments. Write one only for a reason or rule the code cannot show.
- Follow current Kotlin, Compose and MVI good practice, and the patterns already in this project.

## Design system

- Components of the same type are one common component in `core/ui`, with parameters for the differences.
- Colours, theme, text styles, shapes and spacing are defined only in `core/ui/Theme.kt`.
  Screens use `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `MaterialTheme.shapes` and `Space`,
  never their own `Color(0x...)` or `TextStyle(...)`.

## Platforms

- Every shared change is checked on both Android and iOS.

## Interface

- Screens must look the same as CamScanner. Measure with `tools/parity`, not by eye.
- Draw our own icons. Do not copy CamScanner's name, logo or artwork.

## Tools and samples

- Scripts and tools live in `tools/`, with paths that work on any machine.
- Test photos live in `samples/`. They are private and are never committed.

## Commits

- One very short line. No body.
- No `Co-Authored-By` and no other attribution.
