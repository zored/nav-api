# Proto Navigation Plugin - Start Here

## Problem: Cmd+Click Not Working on Proto Files?

This plugin helps you navigate from proto RPC methods to Go/PHP implementations.

**Updated with comprehensive debug logging to find out why navigation doesn't work!**

## Quick Setup

### 1. Install Plugin
```bash
cd /Users/r.akhmerov/IdeaProjects/nav-api
./gradlew buildPlugin --no-daemon --offline
```

Install from: `build/distributions/nav-api-1.0-SNAPSHOT.zip`

### 2. Restart IDE
**IMPORTANT**: `File > Invalidate Caches > Invalidate and Restart`

### 3. Enable Debug Logging
`Help > Diagnostic Tools > Debug Log Settings`

Add this line:
```
ru.payday.navapi:trace
```

Click OK.

### 4. Test Navigation
Open a proto file and Cmd+Click on an RPC method name.

### 5. Check Logs
`Help > Show Log in Finder/Explorer`

Search for: `Searching for implementations`

## What to Read

**If navigation doesn't work**: → **HOW_TO_DEBUG_NAVIGATION.md** ← START HERE!

**Quick reference**: → **QUICK_DEBUG.md**

**Detailed debugging**: → **NAVIGATION_DEBUG.md**

**Previous issues fixed**:
- **INDEXING_FIX.md** - Fixed critical indexing error
- **PERFORMANCE_UPDATE.md** - Performance improvements
- **RUNIDE_FIX.md** - How to build the plugin

## How It Works

### Proto File:
```protobuf
syntax = "proto3";
package myapp.user;

service UserService {
  rpc GetUser(GetUserRequest) returns (GetUserResponse);
}
```

### Go Server:
```go
package main

type UserServiceServer struct{}  // Must end with "Server"

func (s *UserServiceServer) GetUser(ctx context.Context, req *GetUserRequest) (*GetUserResponse, error) {
    return &GetUserResponse{}, nil
}
```

### Cmd+Click on `GetUser` in proto → Navigates to Go implementation

## Requirements

1. **Proto package** matches qualified name expectations
2. **Go struct** name ends with `Server` (e.g., `UserServiceServer`)
3. **Method names** match between proto and Go
4. Files are **indexed** (not in `/gen/`, `/vendor/`, test files)

## Debug Quick Check

After Cmd+Click, run:
```bash
grep "Searching for implementations" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -1
```

Should show:
```
Searching for implementations of: myapp.user.UserService.GetUser
Found 2 Go server implementations
```

If it shows `Found 0`, that's the problem! See **HOW_TO_DEBUG_NAVIGATION.md**.

## Common Issues

| Problem | Solution |
|---------|----------|
| No gutter icons | Wait for indexing (status bar), then re-open file |
| Cmd+Click → nothing | Enable debug logging, check logs |
| "Found 0 implementations" in logs | Files not indexed - check if in `/gen/` or `/vendor/` |
| Wrong qualified name | Check proto `package` declaration |
| Can't find files | Re-index: `File > Invalidate Caches` |

## All Documentation

### Debugging (You Need These!)
- **HOW_TO_DEBUG_NAVIGATION.md** - Main guide for navigation issues
- **QUICK_DEBUG.md** - Quick reference card
- **NAVIGATION_DEBUG.md** - Detailed debugging with examples
- **DEBUG_UPDATE_SUMMARY.md** - What logging was added

### Previous Fixes
- **INDEXING_FIX.md** - Critical indexing error fix
- **PERFORMANCE_UPDATE.md** - Performance improvements
- **DEBUGGING_GUIDE.md** - General troubleshooting
- **RUNIDE_FIX.md** - Build instructions

### Reference
- **CHANGELOG.md** - Version history
- **DEVELOPER_GUIDE.md** - Plugin architecture
- **TESTING_GUIDE.md** - How to test
- **README.md** - Original README

## Need Help?

1. Enable debug logging (see above)
2. Try navigation
3. Export logs:
   ```bash
   grep "ru.payday.navapi" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log > navapi-debug.txt
   ```
4. Share `navapi-debug.txt` with:
   - Your proto file structure
   - Your Go file structure
   - What you expected vs what happened

The logs will show exactly what's happening!
