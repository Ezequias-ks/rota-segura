// swift-tools-version: 5.9
import PackageDescription

let package = Package(
    name: "RotaSegura",
    defaultLocalization: "pt-BR",
    platforms: [
        .iOS(.v16),
        .macOS(.v13),
    ],
    products: [
        .library(
            name: "RotaSeguraCore",
            targets: ["RotaSeguraCore"]
        ),
    ],
    targets: [
        .target(
            name: "RotaSeguraCore",
            path: "Sources/RotaSeguraCore"
        ),
        .testTarget(
            name: "RotaSeguraCoreTests",
            dependencies: ["RotaSeguraCore"],
            path: "Tests/RotaSeguraCoreTests"
        ),
    ]
)
