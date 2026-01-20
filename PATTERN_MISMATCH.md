# Navigation Not Working - Different Code Pattern

## Problem

Your proto: `vkdoc.core_service.NotifyService.SendNotification`

Logs show:
```
Searching for: vkdoc.core_service.NotifyService.SendNotification
Retrying with: NotifyService.SendNotification
Found 0 Go server implementations
```

## Root Cause

Your Go code uses a **different naming pattern** than the indexer expects.

### What Indexer Expects:
```go
type NotifyServiceServer struct {
    // fields
}

func (s *NotifyServiceServer) SendNotification(ctx context.Context, req *SendNotificationRequest) (*SendNotificationResponse, error) {
    // implementation
}
```

Indexer looks for: Struct name ending with "Server" (capital S)

### What Your Code Has:
```go
type server struct {  // ❌ Doesn't end with "Server"
    // fields
}

func (s *server) SendNotification(ctx context.Context, req *core_service.SendNotificationRequest) (*core_service.SendNotificationResponse, error) {
    // implementation
}
```

**Problem**: `server` (lowercase) doesn't match the pattern `*Server` (capital S)

## Why This Happens

The indexer in `GoServerImplementationsIndex.java` has this check:

```java
String receiverType = getReceiverType(receiver);
if (receiverType != null && receiverType.endsWith("Server")) {  // ❌ Case-sensitive!
    String serviceName = receiverType.substring(0, receiverType.length() - 6);
    String qualifiedName = serviceName + "." + methodName;
    // Index it...
}
```

- `NotifyServiceServer` → ends with "Server" ✅ → Indexed
- `server` → doesn't end with "Server" ❌ → NOT indexed

## Solutions

### Option 1: Change Your Go Code (Not Recommended)

Rename your struct to follow gRPC conventions:

```go
type NotifyServiceServer struct {  // or notifyServiceServer
    // fields
}
```

**Pros**: Matches standard gRPC patterns
**Cons**: Large refactoring, breaks existing code

### Option 2: Fix the Indexer (RECOMMENDED)

Make the indexer smarter to detect gRPC methods by:

1. **Case-insensitive check**: `server` → `Server`
2. **Method signature matching**: Look for methods with gRPC signatures
3. **Import detection**: Check if file imports gRPC packages

I'll implement Option 2.

### Option 3: Use Comment Annotations

Add comments to help indexer:

```go
// @grpc-service: NotifyService
type server struct {
}
```

**Pros**: Explicit, flexible
**Cons**: Requires code changes, custom parser

## Common Patterns in Real Projects

### Pattern 1: Standard gRPC (Indexer Supports)
```go
type UserServiceServer struct{}
func (s *UserServiceServer) GetUser(...) {...}
```

### Pattern 2: Generic Name (Your Code - NOT Supported)
```go
type server struct{}
func (s *server) GetUser(...) {...}
```

### Pattern 3: Custom Suffix (NOT Supported)
```go
type UserServiceImpl struct{}
func (s *UserServiceImpl) GetUser(...) {...}
```

### Pattern 4: Interface Embedding (Partial Support)
```go
type server struct {
    pb.UnimplementedUserServiceServer  // Embedded
}
func (s *server) GetUser(...) {...}
```

## Temporary Workaround

While I fix the indexer, you can:

1. **Manual Navigation**: Use IntelliJ's built-in "Find Usages" (Alt+F7)
2. **Search by Name**: Cmd+Shift+O, type method name
3. **Structure View**: Cmd+F12 in proto file, then search

## Next Steps

I'll update the indexer to:

1. Check case-insensitively: `server` matches `Server`
2. Look at method signatures to identify gRPC methods
3. Check for embedded gRPC interfaces
4. Scan imports for gRPC packages

This will make it work with your code pattern.

## Verify Your Pattern

Check your server implementation:

```bash
grep -A 3 "type.*struct" /path/to/your/notify/server.go
```

Then check methods:

```bash
grep "func (s \*server)" /path/to/your/notify/settings.go | head -5
```

If you see lowercase `server` and methods that match proto, that's the issue.
