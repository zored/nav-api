# Critical Limitation: Generic "server" Structs Not Supported

## TL;DR

**Your code pattern is NOT supported by this plugin.**

The plugin expects:
```go
type NotifyServiceServer struct {}
```

Your code has:
```go
type server struct {}  // ❌ Can't determine service name
```

## Why Navigation Doesn't Work

### What Gets Indexed

The indexer looks at the receiver struct name to determine the service:

```go
type UserServiceServer struct {}  // ✅ Service name: "UserService"
func (s *UserServiceServer) GetUser(...) {...}
// → Indexed as: "UserService.GetUser"
```

```go
type server struct {}  // ❌ Service name: ??? (unknown!)
func (s *server) GetUser(...) {...}
// → NOT indexed (can't determine service name)
```

### Your Code Pattern

File: `core-service/src/grpc_handlers/notify/server.go`
```go
type server struct {
    // fields
}
```

File: `core-service/src/grpc_handlers/notify/settings.go`
```go
func (s *server) CreateSettings(...) {...}
func (s *server) DeleteSettings(...) {...}
func (s *server) GetSettingsByCompany(...) {...}
```

**Problem**: The plugin sees `server` but can't know it implements `NotifyService`.

## Solutions

### Solution 1: Rename Struct (RECOMMENDED)

Change your struct name to match the service:

```go
//Before:
type server struct {  // ❌

// After:
type NotifyServiceServer struct {  // ✅
```

Or:
```go
type notifyServiceServer struct {  // ✅ (lowercase also works now)
```

**Pros**:
- Plugin will work immediately
- Follows gRPC conventions
- Self-documenting code

**Cons**:
- Requires code changes
- Need to update all files in the package

### Solution 2: Use Interface Embedding

Embed the generated gRPC interface:

```go
type server struct {
    core_service.UnimplementedNotifyServiceServer  // Add this
    // ... other fields
}
```

**Status**: NOT YET SUPPORTED (future enhancement)

### Solution 3: Use Type Alias

```go
type NotifyServiceServer = server

type server struct {
    // fields
}
```

**Status**: NOT TESTED (might work)

### Solution 4: Manual Navigation

Use IntelliJ's built-in features:

1. **Find Usages**: Alt+F7 on method name in proto
2. **Go to Implementation**: Cmd+Alt+B
3. **Text Search**: Cmd+Shift+F for method name
4. **Structure Search**: Search > Search Structurally

## Why This Is Hard to Fix

To support generic `server` structs, the plugin would need to:

1. **Parse method signatures** to find proto package names
   - `func (s *server) Create(ctx, *core_service.CreateRequest) ...`
   - Extract: `core_service` → Look up proto package → Find service
   - Complex, error-prone

2. **Scan for interface implementations**
   - Check if `server` implements `core_service.NotifyServiceServer` interface
   - Requires type resolution during indexing (forbidden!)

3. **Use file/package naming patterns**
   - File in `/grpc_handlers/notify/` → Service: `NotifyService`
   - Fragile, depends on project structure

4. **Read proto files during Go indexing**
   - Cross-index lookup (slow, complex)
   - Circular dependencies

## Workaround: Index by Method Name

I could make the plugin index by method name only:

```go
func (s *anything) CreateSettings(...) {...}
// → Indexed as: "CreateSettings" (no service name)
```

Then search proto `NotifyService.CreateSettings` → find any `CreateSettings` method.

**Pros**: Works with any struct name
**Cons**: False positives if multiple services have same method names

## Current Plugin Behavior

**Supported Patterns**:
```go
type UserServiceServer struct {}  // ✅
type userServiceServer struct {}  // ✅ (after case-insensitive fix)
type User_ServiceServer struct {} // ✅
```

**NOT Supported**:
```go
type server struct {}        // ❌ Can't determine service
type ServerImpl struct {}    // ❌ Doesn't end with "Server"
type userServer struct {}    // ❌ Ambiguous (User? UserService?)
```

## Recommendation

**For this plugin to work with your codebase**, you need to:

1. Rename structs to follow `<ServiceName>Server` pattern
2. OR use a different navigation solution
3. OR wait for enhanced indexing (complex, no ETA)

## Example Refactoring

**Before**:
```go
// server.go
package notify

type server struct {
    // fields
}

// settings.go
func (s *server) CreateSettings(...) {...}
```

**After**:
```go
// server.go
package notify

type NotifyServiceServer struct {  // Changed
    // fields  
}

// settings.go
func (s *NotifyServiceServer) CreateSettings(...) {...}  // Changed
```

Or use shorter name:
```go
type notifyServer struct {  // Still works (ends with "server")
```

## Check Your Codebase

Find all server structs:
```bash
grep -r "type.*struct" services/*/src/grpc_handlers/*/server.go
```

Check which ones don't end with "Server":
```bash
grep -r "type.*struct" services/*/src/grpc_handlers/*/server.go | grep -v "Server"
```

These won't be indexed by the plugin.

## Summary

**Plugin works for**: Standard gRPC patterns (`TypeServiceServer`)  
**Plugin doesn't work for**: Generic structs (`server`, `impl`, etc.)

Your codebase uses generic struct names, so **navigation won't work** without:
1. Renaming structs, OR
2. Using manual navigation, OR
3. Waiting for a more advanced indexer (complex, uncertain)

**Recommended**: Rename structs to match services (aligns with gRPC best practices).
