# Testing and Debugging Guide

## Overview
This guide explains how to test and debug the Proto Navigation API plugin for IntelliJ IDEA.

## Prerequisites
- IntelliJ IDEA Ultimate 2025.3 or later
- JDK 17 or later
- Gradle (included via Gradle wrapper)

## Building the Plugin

### 1. Build via Command Line
```bash
./gradlew build
```

This will:
- Compile all Java sources
- Run unit tests
- Build the plugin JAR file (located in `build/libs/`)

### 2. Build via IntelliJ IDEA
- Open the project in IntelliJ IDEA
- Wait for Gradle sync to complete
- Use `Build > Build Project` (Cmd+F9 / Ctrl+F9)

## Running Tests

### Unit Tests via Command Line
```bash
./gradlew test
```

### Unit Tests via IntelliJ IDEA
- Right-click on `src/test/java` directory
- Select `Run 'All Tests'`
- Or run individual test classes

### Test Coverage
```bash
./gradlew test jacocoTestReport
```
View coverage report at: `build/reports/jacoco/test/html/index.html`

## Running the Plugin in Debug Mode

### Method 1: Using Gradle Task (Recommended)
```bash
./gradlew runIde
```

This will:
1. Build the plugin
2. Download IntelliJ IDEA Ultimate 2025.3 (if not cached)
3. Install the plugin in a sandboxed IDE instance
4. Launch the IDE with the plugin loaded

### Method 2: Using IntelliJ IDEA Run Configuration
1. Open the project in IntelliJ IDEA
2. Go to `Run > Edit Configurations...`
3. Click `+` and select `Gradle`
4. Configure:
   - Name: `Run Plugin IDE`
   - Gradle project: `nav-api`
   - Tasks: `runIde`
   - Arguments: `--stacktrace` (optional, for more detailed output)
5. Click `OK`
6. Click the `Debug` button (Shift+F9)

### Method 3: Remote Debugging
For advanced debugging scenarios:

1. Start the plugin IDE with debug enabled:
```bash
./gradlew runIde --debug-jvm
```

2. In your main IntelliJ IDEA, create a Remote JVM Debug configuration:
   - Host: `localhost`
   - Port: `5005`
   - Debugger mode: `Attach to remote JVM`

3. Start debugging from the main IDE

## Setting Breakpoints

### In Index Classes
Set breakpoints in:
- `ProtoElementsIndex.getIndexer()` - When proto files are indexed
- `GoServerImplementationsIndex.getIndexer()` - When Go files are indexed
- `GoClientCallsIndex.getIndexer()` - When Go client calls are indexed
- `PhpClientCallsIndex.getIndexer()` - When PHP files are indexed

### In Navigation Handlers
Set breakpoints in:
- `ProtoGotoDeclarationHandler.getGotoDeclarationTargets()` - When navigating from proto
- `GoGotoDeclarationHandler.getGotoDeclarationTargets()` - When navigating from Go
- `PhpGotoDeclarationHandler.getGotoDeclarationTargets()` - When navigating from PHP

### In Line Marker Providers
Set breakpoints in:
- `ProtoLineMarkerProvider.getLineMarkerInfo()` - For gutter icons in proto files
- `GoLineMarkerProvider.getLineMarkerInfo()` - For gutter icons in Go files
- `PhpLineMarkerProvider.getLineMarkerInfo()` - For gutter icons in PHP files

## Testing the Plugin Manually

### 1. Prepare Test Project
Create a test project in the sandboxed IDE with:

**greeter.proto**:
```protobuf
syntax = "proto3";
package test.api;

service GreeterService {
  rpc SayHello (HelloRequest) returns (HelloResponse);
}

message HelloRequest {
  string name = 1;
}

message HelloResponse {
  string message = 1;
}
```

**server.go**:
```go
package main

import (
    "context"
    pb "test/api"
)

type GreeterServiceServer struct {
    pb.UnimplementedGreeterServiceServer
}

func (s *GreeterServiceServer) SayHello(ctx context.Context, req *pb.HelloRequest) (*pb.HelloResponse, error) {
    return &pb.HelloResponse{Message: "Hello, " + req.Name}, nil
}
```

**client.go**:
```go
package main

import (
    "context"
    pb "test/api"
)

func callService() {
    client := pb.NewGreeterServiceClient(nil)
    resp, _ := client.SayHello(context.Background(), &pb.HelloRequest{Name: "World"})
}
```

**client.php**:
```php
<?php
$client = new \Test\Api\GreeterServiceClient('localhost:50051', []);
$request = new HelloRequest();
list($response, $status) = $client->SayHello($request)->wait();
```

### 2. Trigger Indexing
- Open all files in the editor
- Use `File > Invalidate Caches / Restart` if needed
- Wait for indexing to complete (check status bar)

### 3. Test Navigation Features

#### From Proto to Implementations:
1. Open `greeter.proto`
2. Place cursor on `SayHello` method name
3. Press `Cmd+B` (Mac) or `Ctrl+B` (Windows/Linux)
4. You should see navigation options to:
   - Go server implementation
   - Go client call
   - PHP client call

#### From Implementation to Proto:
1. Open `server.go`
2. Place cursor on `SayHello` method name
3. Press `Cmd+B`
4. Should navigate to proto definition

#### Gutter Icons:
1. Look for icons in the left gutter:
   - Proto files: Icon next to method declarations
   - Go files: Icon next to server method implementations
   - PHP files: Icon next to client method calls
2. Click the icon to navigate

## Troubleshooting

### Plugin Not Loading
- Check `build/idea-sandbox/plugins/` for the plugin
- Check IDE logs: `Help > Show Log in Finder/Explorer`
- Look for errors related to `ru.payday.navapi`

### Indexing Not Working
- Check that files have correct extensions (.proto, .go, .php)
- Verify plugin dependencies are loaded:
  - Protocol Buffers plugin
  - Go plugin
  - PHP plugin
- Check `Help > Diagnostic Tools > Index Viewer`

### Navigation Not Working
1. Enable debug logging:
   - Add to `idea.log` configuration:
   ```
   #ru.payday.navapi:trace
   ```
2. Check that indexes contain data:
   - Use `Tools > Internal Actions > Index Viewer`
   - Search for `ru.payday.navapi.*` indexes
3. Verify PSI structure:
   - Use `Tools > Internal Actions > PSI Viewer`

### Breakpoints Not Hitting
- Verify you're debugging the sandboxed IDE, not the main IDE
- Check that the plugin is actually loaded in the sandboxed IDE
- Look at `Help > About` in the sandboxed IDE to see installed plugins

## Performance Testing

### Check Index Performance
```bash
./gradlew runIde --args="inspect /path/to/test/project /path/to/output profile.index"
```

### Monitor Memory Usage
- In sandboxed IDE: `Help > Diagnostic Tools > Show Memory Indicator`
- Watch memory while indexing large projects

## Publishing the Plugin

### 1. Build Distribution
```bash
./gradlew buildPlugin
```
Output: `build/distributions/nav-api-1.0-SNAPSHOT.zip`

### 2. Verify Plugin Descriptor
```bash
./gradlew verifyPlugin
```

### 3. Install Locally
- In IntelliJ IDEA: `Settings > Plugins > ⚙️ > Install Plugin from Disk...`
- Select the ZIP file from `build/distributions/`

## Continuous Integration

### GitHub Actions Example
```yaml
name: Build
on: [push, pull_request]
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Build plugin
        run: ./gradlew build
      - name: Run tests
        run: ./gradlew test
      - name: Upload artifact
        uses: actions/upload-artifact@v3
        with:
          name: plugin-distribution
          path: build/distributions/*.zip
```

## Additional Resources

- [IntelliJ Platform SDK DevGuide](https://plugins.jetbrains.com/docs/intellij/welcome.html)
- [IntelliJ Platform Explorer](https://plugins.jetbrains.com/intellij-platform-explorer)
- [Protocol Buffers Plugin API](https://github.com/protocolbuffers/protobuf/tree/main/editors/intellij)
- [Go Plugin API](https://plugins.jetbrains.com/plugin/9568-go)
- [PHP Plugin API](https://plugins.jetbrains.com/plugin/6610-php)
