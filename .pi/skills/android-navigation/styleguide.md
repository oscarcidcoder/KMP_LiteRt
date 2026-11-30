# Navigation 3 Style Guide

This project contains the guide for using the Navigation 3 library. To maintain consistency and discoverability, follow these guidelines.

## General Principles

- **Single Concept**: Each item should introduce a single concept. Avoid making existing items more complex; instead, create a new item for a new concept.
- **Modern Android**: Use Jetpack Compose, Material 3, and Kotlin Coroutines/Flow where appropriate.
- **Edge-to-Edge**: All activities should support edge-to-edge display using `setEdgeToEdgeConfig()`.

## Navigation 3 Patterns

- **Routes**: Use `@Serializable` classes or objects that implement `NavKey` for routes.
- **Back Stack**: Use `rememberNavBackStack()` for standard navigation or `rememberSaveable` with `mutableStateListOf` for custom back stack management (e.g., `Parcelable` routes).
- **Entry Provider**: Prefer the `entryProvider` DSL for defining navigation entries.
  - Exception: "Basic" items
- **Resumed Navigation**: Use `dropUnlessResumed` for navigation actions (e.g., button clicks that update navigation state) to prevent multiple rapid clicks or navigation from background.
  - Exception: Optional for the click handlers used by `NavigationBarItem`, `NavigationRailItem`, or equivalent composables for navigate between top-level destinations.
- **Scenes**: Implementations of the `Scene` interface should be data classes or implement `equals` and `hashcode` to ensure that the same `Scene` is used when appropriate.
- **Entry Decorators**: When overriding the default `entryDecorators` list on `NavDisplay` (or calling `rememberDecoratedNavEntries`), ensure that `rememberSaveableStateHolderNavEntryDecorator()` is included (typically as the first decorator in the list). This ensures that `rememberSaveable` state functions correctly inside the `NavEntry` content across configuration changes and back stack inactive states.

## Code Style

- Follow the [official Kotlin style guide](https://kotlinlang.org/docs/coding-conventions.html).
- Use descriptive names for routes and composables.
- Ensure all new files have the appropriate license header.
- Validate that there are no unused imports.