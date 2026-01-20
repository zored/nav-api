# Proto Navigation API - Developer Guide

## Quick Start

This IntelliJ IDEA plugin provides bidirectional navigation between Protocol Buffer definitions and their implementations in Go and PHP.

## Building

```bash
# Build the plugin (first build downloads IntelliJ IDEA ~1.2GB, takes 10-15 min)
./gradlew build

# Build without tests
./gradlew build -x test

# Create distribution ZIP
./gradlew buildPlugin
# Output: build/distributions/nav-api-1.0-SNAPSHOT.zip
```

## Testing

```bash
# Run all unit tests
./gradlew test

# View test report
open build/reports/tests/test/index.html  # macOS
xdg-open build/reports/tests/test/index.html  # Linux
```

## Running in Development

```bash
# Launch sandboxed IDE with plugin installed
./gradlew runIde

# This opens a separate IntelliJ IDEA instance with the plugin loaded
```

## Debugging

### Using IntelliJ IDEA

1. Open this project in IntelliJ IDEA
2. Create Gradle run configuration:
   - **Run > Edit Configurations...**
   - Click **+** > **Gradle**
   - Name: `Debug Plugin`
   - Tasks: `runIde`
   - Click **OK**
3. Click **Debug** button (Shift+F9)
4. Set breakpoints in the code
5. Test in the sandboxed IDE that opens

### Key Breakpoint Locations

- `ProtoElementsIndex.getIndexer()` - Proto file indexing
- `ProtoGotoDeclarationHandler.getGotoDeclarationTargets()` - Navigation from proto
- `ProtoLineMarkerProvider.getLineMarkerInfo()` - Gutter icons in proto

## Manual Testing

### Create Test Files in Sandboxed IDE

**test.proto**:
```protobuf
syntax = "proto3";
package test;

service MyService {
  rpc MyMethod (Request) returns (Response);
}

message Request { string name = 1; }
message Response { string message = 1; }
```

**server.go**:
```go
type MyServiceServer struct {}

func (s *MyServiceServer) MyMethod(ctx context.Context, req *pb.Request) (*pb.Response, error) {
    return &pb.Response{Message: "Hello"}, nil
}
```

**client.go**:
```go
func call() {
    client := pb.NewMyServiceClient(nil)
    resp, _ := client.MyMethod(ctx, &pb.Request{Name: "test"})
}
```

**client.php**:
```php
<?php
$client = new \Test\MyServiceClient('localhost:50051', []);
$response = $client->MyMethod(new Request())->wait();
```

### Test Navigation

1. **Proto to Implementation**:
   - Open `test.proto`
   - Click on `MyMethod`
   - Press Cmd+B (Mac) or Ctrl+B (Windows/Linux)
   - Should show popup with Go/PHP implementations

2. **Implementation to Proto**:
   - Open `server.go`
   - Click on `MyMethod`
   - Press Cmd+B
   - Should navigate to proto

3. **Gutter Icons**:
   - Look for icons in left gutter
   - Click to navigate

## Installation

```bash
# Build
./gradlew buildPlugin

# Install in IntelliJ IDEA:
# Settings > Plugins > ⚙️ > Install Plugin from Disk...
# Select: build/distributions/nav-api-1.0-SNAPSHOT.zip
```

## Troubleshooting

### Build Issues

```bash
# Clean build
./gradlew clean build --no-daemon

# Check Gradle status
./gradlew --status

# Stop all Gradle daemons
./gradlew --stop
```

### Plugin Not Working

1. **Check logs**: Help > Show Log in Finder/Explorer
2. **Rebuild indexes**: File > Invalidate Caches / Restart
3. **Verify plugins installed**: Settings > Plugins
   - Protocol Buffers
   - Go
   - PHP

### Navigation Not Working

1. Wait for indexing to complete (status bar)
2. Check file extensions (.proto, .go, .php)
3. Verify naming conventions:
   - Go servers: `*Server` receiver types
   - Go clients: `*Client` types
   - PHP clients: `*Client` classes

## Project Structure

```
src/main/java/ru/payday/navapi/
├── index/              # File indexers
├── markers/            # Gutter icon providers
├── navigation/         # Go-to-declaration handlers
├── model/              # Data models
└── util/               # Utilities

src/test/java/          # Unit tests
src/test/resources/     # Test fixtures
```

## Key Technologies

- **IntelliJ Platform SDK** - Plugin framework
- **FileBasedIndex** - Fast lookups
- **GotoDeclarationHandler** - Keyboard navigation
- **LineMarkerProvider** - Gutter icons
- **PSI (Program Structure Interface)** - Code parsing

## Documentation

- **TESTING_GUIDE.md** - Comprehensive testing and debugging guide
- **IMPLEMENTATION_SUMMARY.md** - Architecture and implementation details
- **README.md** (original) - Requirements specification

## Requirements

- IntelliJ IDEA Ultimate 2024.3+
- Java 17+
- Protocol Buffers, Go, and PHP plugins

## Support

- Email: support@payday.ru
- [IntelliJ Platform SDK Docs](https://plugins.jetbrains.com/docs/intellij/)

---

**TIP**: First build takes 10-15 minutes to download IntelliJ IDEA. Subsequent builds are much faster.
