# Survival Economy

A Fabric server economy mod for Minecraft 26.4.1.

## Planned features

- Virtual player balances
- Configurable item sales through `sell.yml`
- A custom inventory shop configured through `shop.yml`
- A shared shop menu opened by `/shop` and a configured shop chest
- Separate buying and selling flows
- Administrative economy commands
- Validated configuration loading and persistent balance storage

## Development

The project targets Java 25, Minecraft 26.4.1, Fabric Loader 0.20.1, and Fabric API 0.170.0+26.4.1.

Build with:

```sh
./gradlew clean build
```

The built mod is written to `build/libs/`.
