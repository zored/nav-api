# Quick Navigation Debug Reference

## Setup (Do Once)

1. Install plugin: `build/distributions/nav-api-1.0-SNAPSHOT.zip`
2. Restart IDE: `File > Invalidate Caches > Invalidate and Restart`
3. Enable logging: `Help > Diagnostic Tools > Debug Log Settings`
   ```
   ru.payday.navapi:trace
   ```

## When Cmd+Click Doesn't Work

### Step 1: Check Logs Immediately
```bash
tail -f ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | grep navapi
```

### Step 2: Look For

✅ **SUCCESS**:
```
Searching for implementations of: myapp.UserService.GetUser
Found 2 Go server implementations
Successfully converted 2 targets to PsiElements
```

❌ **PROBLEM - No Index**:
```
Searching for implementations of: myapp.UserService.GetUser
Found 0 Go server implementations
No implementations found
```
→ Files not indexed. Re-index or check file locations.

❌ **PROBLEM - Wrong Name**:
```
Detected service method: UserService.GetUser
Searching for implementations of: UserService.GetUser
```
But your proto has `package myapp;`
→ Package name mismatch. Check proto package vs Go struct naming.

❌ **PROBLEM - Can't Find Files**:
```
Found 2 Go server implementations
Could not find file: /path/to/server.go
Converted only 0 of 2 targets
```
→ Files moved or paths wrong. Re-index.

## Quick Checks

### Check What's Indexed
```
Help > Diagnostic Tools > Index Diagnostics
```
Find: `ru.payday.navapi.go.server`
Should show files and size.

### Check Indexing Logs
```bash
grep "Found server method" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -20
```

Should show:
```
Found server method: myapp.UserService.GetUser in user_server.go
```

### Check Proto Package
```protobuf
package myapp.user;  // → Qualified names will be: myapp.user.ServiceName.Method
```

### Check Go Struct Name
```go
type UserServiceServer struct{}  // Must end with "Server"

func (s *UserServiceServer) GetUser(...)  // Method name must match proto
```

## Common Fixes

| Problem | Fix |
|---------|-----|
| No gutter icons | Wait for indexing to finish (check status bar) |
| Cmd+Click shows nothing | Enable debug logging and check logs |
| Wrong navigation target | Re-index: `File > Invalidate Caches` |
| "No implementations found" in logs | Check if files are in `/gen/`, `/vendor/`, or test files (these are skipped) |
| Package mismatch | Make proto `package` match your qualified name expectations |

## Test with Minimal Example

**test.proto:**
```protobuf
syntax = "proto3";
package test;

service TestService {
  rpc TestMethod(TestRequest) returns (TestResponse);
}
message TestRequest {}
message TestResponse {}
```

**test_server.go:**
```go
package main

type TestServiceServer struct{}

func (s *TestServiceServer) TestMethod(ctx context.Context, req *TestRequest) (*TestResponse, error) {
    return &TestResponse{}, nil
}
```

1. Create files
2. Wait for indexing
3. Check logs: `grep "test.TestService.TestMethod" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log`
4. Should see: `Found server method: test.TestService.TestMethod`
5. Try Cmd+Click on `TestMethod` in proto

## Log Locations

- **macOS**: `~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log`
- **Linux**: `~/.cache/JetBrains/IntelliJIdea2025.3/log/idea.log`
- **Windows**: `%APPDATA%\JetBrains\IntelliJIdea2025.3\log\idea.log`

Or use: `Help > Show Log in Finder/Explorer`

## Debug Commands

```bash
# Real-time log monitoring
tail -f ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | grep -E "navapi|GotoDeclaration|Found.*method"

# Get all navigation events
grep "GotoDeclaration triggered\|Searching for implementations" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -20

# Get all indexed methods
grep "Found server method" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -50

# Get errors
grep "WARN\|ERROR" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | grep navapi
```

## Key Points

1. **Qualified Name** = proto package + "." + service + "." + method
   - Proto: `package myapp.user; service UserService { rpc GetUser(...) }`
   - Qualified: `myapp.user.UserService.GetUser`
   - Must match exactly!

2. **Go Struct** must end with "Server"
   - `UserServiceServer` ✅
   - `UserServiceImpl` ❌

3. **Files Skipped**:
   - `/gen/`, `/generated/`
   - `/vendor/`, `/node_modules/`
   - `*_test.go`, `*Test.php`
   - `/build/`, `/dist/`

4. **Re-index** after changes:
   - `File > Invalidate Caches > Invalidate and Restart`

## Need More Help?

See detailed guide: `NAVIGATION_DEBUG.md`
