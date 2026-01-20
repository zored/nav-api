# Navigation Not Working? Debug It!

## Quick Start

1. **Enable Debug Logging**
   - `Help > Diagnostic Tools > Debug Log Settings`
   - Add: `ru.payday.navapi:trace`
   - Click OK

2. **Try Navigation**
   - Cmd+Click (or Cmd+B) on RPC method in .proto file

3. **Check Logs**
   - `Help > Show Log in Finder/Explorer`
   - Search for: `Searching for implementations`

## What You'll See

### ✅ Working:
```
Searching for implementations of: myapp.user.UserService.GetUser
Found 2 Go server implementations for myapp.user.UserService.GetUser
Successfully converted 2 targets to PsiElements
```
Navigation should work!

### ❌ Not Working - No Index Data:
```
Searching for implementations of: myapp.user.UserService.GetUser  
Found 0 Go server implementations
No implementations found
```
**Cause**: Files not indexed  
**Fix**: `File > Invalidate Caches > Invalidate and Restart`

### ❌ Not Working - Name Mismatch:
```
Detected service method: UserService.GetUser
Searching for implementations of: UserService.GetUser
```
But your proto has `package myapp.user;`

**Cause**: Package name not included in qualified name  
**Fix**: Check proto package matches your expectations

### ❌ Not Working - Files Not Found:
```
Found 2 Go server implementations
Could not find file: /Users/you/project/server.go
Converted only 0 of 2 targets to PsiElements
```
**Cause**: Files moved or paths wrong  
**Fix**: Re-index: `File > Invalidate Caches`

## Key Requirements

### Proto File:
```protobuf
syntax = "proto3";
package myapp.user;  // ← This becomes part of qualified name

service UserService {  // ← Service name
  rpc GetUser(GetUserRequest) returns (GetUserResponse);  // ← Method name
}
```
→ Qualified name: `myapp.user.UserService.GetUser`

### Go Server File:
```go
package main

// Struct name MUST end with "Server"
type UserServiceServer struct{}

// Method name must match proto
func (s *UserServiceServer) GetUser(ctx context.Context, req *GetUserRequest) (*GetUserResponse, error) {
    return &GetUserResponse{}, nil
}
```

### Match Required:
- Proto: `package myapp.user; service UserService { rpc GetUser(...) }`
- Go: `type UserServiceServer struct{} ... func (s *UserServiceServer) GetUser(...)`
- Index key: `myapp.user.UserService.GetUser`

## Quick Diagnostic

Run this after Cmd+Click:
```bash
# Get recent navigation logs
grep "Searching for implementations" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -5
```

Run this to see what's indexed:
```bash
# Check what methods are indexed
grep "Found server method" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -20
```

## Files That Are Skipped (Not Indexed)

- `/gen/` and `/generated/` - auto-generated code
- `/vendor/` and `/node_modules/` - dependencies
- `*_test.go` and `*Test.php` - test files
- `/build/` and `/dist/` - build outputs

If your implementation is in these directories, it won't be indexed!

## Still Not Working?

### Check Index Status:
```
Help > Diagnostic Tools > Index Diagnostics
```
Look for: `ru.payday.navapi.go.server`

Should show:
- Files indexed: > 0
- Size: > 0 bytes

### Check These:
1. ✅ IntelliJ recognizes .proto as protobuf (should have protobuf icon)
2. ✅ Go plugin is enabled
3. ✅ Protocol Buffers plugin is enabled
4. ✅ Files are in project scope (not excluded)
5. ✅ Indexing is complete (check status bar)

### Get Full Debug Info:
```bash
# Export all nav-api logs
grep "ru.payday.navapi" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log > navapi-debug.txt
```

Share `navapi-debug.txt` along with:
- Your proto file structure
- Your Go file structure
- Expected behavior

## Detailed Guides

- **QUICK_DEBUG.md** - Quick reference card
- **NAVIGATION_DEBUG.md** - Comprehensive debugging guide  
- **DEBUGGING_GUIDE.md** - General troubleshooting
- **PERFORMANCE_UPDATE.md** - Performance tips

## Common Issues Summary

| Symptom | Cause | Solution |
|---------|-------|----------|
| No gutter icons | Indexing not complete | Wait for indexing (status bar) |
| Cmd+Click → nothing | Check logs | Enable debug logging |
| "Found 0 implementations" | Not indexed | Re-index or check file location |
| Wrong qualified name | Package mismatch | Check proto package declaration |
| Files not found | Paths changed | Re-index |
| Struct not detected | Name doesn't end with "Server" | Rename to `*ServiceServer` |
