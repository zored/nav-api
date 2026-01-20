# Quick Start Guide - Proto Navigation API Plugin

## What Does This Plugin Do?

This plugin allows you to **navigate between Protocol Buffer definitions and their Go/PHP implementations** directly in IntelliJ IDEA. 

Click on a service method in your `.proto` file → jump to where it's implemented in your Go server or called by Go/PHP clients!

## Installation

### Option 1: Build from Source (Recommended for Development)

```bash
cd /Users/r.akhmerov/IdeaProjects/nav-api
./gradlew buildPlugin
```

Then in IntelliJ IDEA Ultimate:
1. Open `Settings` → `Plugins`
2. Click the gear icon ⚙️ → `Install Plugin from Disk...`
3. Select: `build/distributions/nav-api-1.0-SNAPSHOT.zip`
4. Restart IDE

### Option 2: Run in Development Mode

```bash
./gradlew runIde
```

This launches a sandboxed IntelliJ IDEA with the plugin pre-installed.

## Prerequisites

**Required Plugins** (must be installed):
- ✅ [Protocol Buffers](https://plugins.jetbrains.com/plugin/14004-protocol-buffers)
- ✅ [Go](https://plugins.jetbrains.com/plugin/9568-go)
- ✅ [PHP](https://plugins.jetbrains.com/plugin/6610-php)

**Software Requirements**:
- IntelliJ IDEA Ultimate 2024.3+
- JDK 17+

## Usage

### Navigation from Proto → Implementation

1. **Open a `.proto` file** with service definitions:
   ```protobuf
   service GreeterService {
     rpc SayHello (HelloRequest) returns (HelloResponse);
   }
   ```

2. **Click on method name** (`SayHello`) or press `Cmd+B` (Mac) / `Ctrl+B` (Win/Linux)

3. **Choose your target** from the popup:
   - `GreeterService.SayHello (server implementation)` → Go server
   - `GreeterService.SayHello (client call)` → Go client
   - `GreeterService.SayHello (client call)` → PHP client

### Navigation from Implementation → Proto

1. **Open a Go server file**:
   ```go
   func (s *GreeterServiceServer) SayHello(ctx context.Context, req *pb.HelloRequest) (*pb.HelloResponse, error) {
       // implementation
   }
   ```

2. **Click on method name** (`SayHello`) or press `Cmd+B` / `Ctrl+B`

3. **Jumps to proto definition** automatically

### Visual Navigation with Gutter Icons

Look for icons in the left gutter (margin) of your editor:

- **In `.proto` files**: 📍 Icon next to methods → click to see all implementations
- **In `.go` files**: 📍 Icon next to server methods → click to jump to proto
- **In `.php` files**: 📍 Icon next to client calls → click to jump to proto

## Example Project Structure

```
my-project/
├── proto/
│   └── greeter.proto          # Service definitions
├── server/
│   └── greeter_server.go      # Go server implementation
├── client/
│   ├── greeter_client.go      # Go client
│   └── greeter_client.php     # PHP client
```

### Example Files

**greeter.proto**:
```protobuf
syntax = "proto3";
package api;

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

**greeter_server.go**:
```go
package server

import (
    "context"
    pb "myproject/proto/api"
)

type GreeterServiceServer struct {
    pb.UnimplementedGreeterServiceServer
}

func (s *GreeterServiceServer) SayHello(ctx context.Context, req *pb.HelloRequest) (*pb.HelloResponse, error) {
    return &pb.HelloResponse{
        Message: "Hello, " + req.Name,
    }, nil
}
```

**greeter_client.php**:
```php
<?php
$client = new \Api\GreeterServiceClient('localhost:50051', []);
$request = new HelloRequest();
$request->setName('World');
list($response, $status) = $client->SayHello($request)->wait();
```

## Testing Your Setup

### Step 1: Create Test Files

1. **Create `greeter.proto`** (copy example above)
2. **Create `greeter_server.go`** (copy example above)
3. **Create `greeter_client.php`** (copy example above)

### Step 2: Wait for Indexing

Watch the status bar at the bottom of IDE:
- "Indexing..." → Wait for it to complete
- If it doesn't auto-index: `File` → `Invalidate Caches / Restart`

### Step 3: Test Navigation

1. Open `greeter.proto`
2. Put cursor on `SayHello`
3. Press `Cmd+B` (or `Ctrl+B`)
4. You should see navigation popup with Go and PHP targets!

## Debugging

### Plugin Not Working?

**Check 1: Required plugins installed?**
```
Settings → Plugins → Search for:
- "Protocol Buffers" ✓
- "Go" ✓
- "PHP" ✓
```

**Check 2: Indexing complete?**
- Look at bottom status bar
- Wait for "Indexing..." to finish

**Check 3: File extensions correct?**
- `.proto` for Protocol Buffer files
- `.go` for Go files
- `.php` for PHP files

**Check 4: View logs**
```
Help → Show Log in Finder (Mac) / Explorer (Win)
```
Search for errors containing `ru.payday.navapi`

### Still Not Working?

Enable debug mode:
1. `Help` → `Diagnostic Tools` → `Debug Log Settings`
2. Add: `#ru.payday.navapi`
3. Reproduce the issue
4. Check logs again

## Development Mode

### Run Plugin in Sandbox

```bash
./gradlew runIde
```

This starts a separate IntelliJ IDEA instance with:
- ✅ Plugin pre-installed
- ✅ Fresh configuration
- ✅ Isolated from your main IDE

### Debug Plugin Code

1. Open `nav-api` project in IntelliJ IDEA
2. Create Gradle run configuration:
   - **Name**: Debug Plugin
   - **Gradle project**: nav-api
   - **Tasks**: `runIde`
3. Set breakpoints in plugin code
4. Click Debug button (🐛)
5. Sandboxed IDE launches → test your changes

### Run Tests

```bash
# Run all tests
./gradlew test

# View test report
open build/reports/tests/test/index.html
```

## Keyboard Shortcuts

| Action | Mac | Windows/Linux |
|--------|-----|---------------|
| Go to Declaration | `Cmd+B` | `Ctrl+B` |
| Go to Implementation | `Cmd+Alt+B` | `Ctrl+Alt+B` |
| Find Usages | `Cmd+Alt+F7` | `Ctrl+Alt+F7` |

## Performance Tips

### For Large Projects

1. **Exclude generated code** from indexing:
   ```
   Settings → Project → Ignored Files and Folders
   → Add generated proto code directories
   ```

2. **Increase memory** if needed:
   ```
   Help → Edit Custom VM Options
   → Add: -Xmx4096m
   ```

3. **Disable unused plugins** to speed up IDE:
   ```
   Settings → Plugins → Disable unused plugins
   ```

## Common Issues

### Issue: "Cannot resolve symbol 'PbFile'"

**Cause**: Protocol Buffers plugin not installed

**Fix**: Install [Protocol Buffers plugin](https://plugins.jetbrains.com/plugin/14004-protocol-buffers)

---

### Issue: Navigation popup is empty

**Cause**: Indexing not complete or naming mismatch

**Fix**:
1. Wait for indexing to complete
2. Check that Go receiver matches proto service name:
   - Proto: `service GreeterService { ... }`
   - Go: `func (s *GreeterServiceServer) ...` ✓
   - Service name: `GreeterService` → Receiver: `GreeterServiceServer`

---

### Issue: Gutter icons not showing

**Cause**: Line markers disabled or PSI not resolved

**Fix**:
1. Check: `Settings` → `Editor` → `General` → `Gutter Icons` → Enable all
2. Try: `File` → `Invalidate Caches / Restart`

---

### Issue: Build fails with "Gradle version incompatible"

**Cause**: Wrong Gradle version

**Fix**: Already configured to use Gradle 8.5 in `gradle/wrapper/gradle-wrapper.properties`

## Next Steps

1. **Read detailed docs**: See `TESTING_GUIDE.md` for comprehensive testing instructions
2. **Read implementation**: See `IMPLEMENTATION_SUMMARY.md` for architecture details
3. **Customize plugin**: Edit source code in `src/main/java/ru/payday/navapi/`
4. **Add features**: Follow the existing patterns to add more languages

## Support

- 📧 Email: support@payday.ru
- 📁 Logs: `Help` → `Show Log in Finder/Explorer`
- 🔍 Index Viewer: `Tools` → `Internal Actions` → `Index Viewer`
- 🔍 PSI Viewer: `Tools` → `Internal Actions` → `PSI Viewer`

## Quick Reference

```bash
# Build plugin
./gradlew build

# Run plugin in sandbox
./gradlew runIde

# Run tests
./gradlew test

# Build distribution ZIP
./gradlew buildPlugin

# Clean build artifacts
./gradlew clean
```

---

**Need help?** Check the logs first: `Help → Show Log in Finder/Explorer`

**Happy coding! 🚀**
