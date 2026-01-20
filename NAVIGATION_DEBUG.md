# Navigation Debugging Guide - Cmd+Click Not Working

## Problem
When you Cmd+Click (or Cmd+B) on a proto file RPC method, navigation shows "no result" or doesn't work.

## Updated Plugin with Debug Logging

The plugin now includes comprehensive debug logging to help diagnose navigation issues.

## Installation

1. Build the updated plugin:
```bash
cd /Users/r.akhmerov/IdeaProjects/nav-api
./gradlew buildPlugin --no-daemon --offline
```

2. Install: `build/distributions/nav-api-1.0-SNAPSHOT.zip`

3. **IMPORTANT**: `File > Invalidate Caches > Invalidate and Restart`

## Enable Debug Logging

### Step 1: Configure Logging

Go to: `Help > Diagnostic Tools > Debug Log Settings`

Add these lines:
```
ru.payday.navapi:trace
ru.payday.navapi.navigation:debug
ru.payday.navapi.markers:debug
ru.payday.navapi.util:debug
ru.payday.navapi.index:debug
```

Click **OK**.

### Step 2: Test Navigation

1. Open a `.proto` file with a service and method:
```protobuf
syntax = "proto3";
package myapp.user;

service UserService {
  rpc GetUser(GetUserRequest) returns (GetUserResponse);
}

message GetUserRequest {
  string user_id = 1;
}

message GetUserResponse {
  string name = 1;
}
```

2. Try **Cmd+Click** (or **Cmd+B**) on `GetUser` method name

3. Check logs immediately

### Step 3: View Logs

Go to: `Help > Show Log in Finder/Explorer`

Open `idea.log` and search for recent entries containing:
- `ru.payday.navapi`
- `GotoDeclaration triggered`
- `Searching for implementations`

## What to Look For in Logs

### Successful Navigation Example:
```
[INFO] GotoDeclaration triggered at offset 123, element: PsiElement, text: 'GetUser'
[INFO] Parent element: PbServiceMethod
[DEBUG] Detected service method: myapp.user.UserService.GetUser
[INFO] Searching for implementations of: myapp.user.UserService.GetUser
[INFO] Found 2 Go server implementations for myapp.user.UserService.GetUser
[INFO] Found 0 Go client calls for myapp.user.UserService.GetUser
[INFO] Found 0 PHP client calls for myapp.user.UserService.GetUser
[INFO] Total targets found: 2 for myapp.user.UserService.GetUser
[DEBUG] Converting 2 NavigationTargets to PsiElements
[DEBUG] Added navigation target: UserService.GetUser (server implementation) at /path/to/server.go:45
[DEBUG] Added navigation target: UserService.GetUser (server implementation) at /path/to/server2.go:78
[INFO] Successfully converted 2 targets to PsiElements
```

### Failed Navigation - No Implementations Found:
```
[INFO] GotoDeclaration triggered at offset 123, element: PsiElement, text: 'GetUser'
[DEBUG] Parent element: PbServiceMethod
[DEBUG] Detected service method: myapp.user.UserService.GetUser
[INFO] Searching for implementations of: myapp.user.UserService.GetUser
[INFO] Found 0 Go server implementations for myapp.user.UserService.GetUser
[INFO] Found 0 Go client calls for myapp.user.UserService.GetUser
[INFO] Found 0 PHP client calls for myapp.user.UserService.GetUser
[WARN] No implementations found for: myapp.user.UserService.GetUser
```

**This means**: The index has no entries for this qualified name.

### Failed Navigation - Wrong Qualified Name:
```
[DEBUG] Detected service method: user.UserService.GetUser
```

If the qualified name doesn't match your Go code, that's the problem!

## Common Issues and Solutions

### Issue 1: Wrong Qualified Name

**Logs show:**
```
[DEBUG] Detected service method: user.UserService.GetUser
```

But your Go code has:
```go
type MyAppUserServiceServer struct{}  // Expects: myapp.user.UserService
```

**Problem**: Package name mismatch between proto and index

**Check**:
1. Proto package: `package myapp.user;`
2. Go struct name: Must match service name + "Server"
3. Check index logs for what was indexed:
   ```bash
   grep "Found server method" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
   ```

**Solution**: Make sure proto package matches the qualified name pattern your Go code uses.

### Issue 2: Index is Empty

**Logs show:**
```
[INFO] Found 0 Go server implementations for myapp.user.UserService.GetUser
```

**Problem**: Files not indexed or indexing failed

**Check Index**:
```
Help > Diagnostic Tools > Index Diagnostics
```

Look for `ru.payday.navapi.go.server` - should show files indexed.

**Check Indexing Logs**:
```bash
grep "Scanning Go file for server\|Found server method" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -50
```

Should show:
```
[DEBUG] Scanning Go file for server implementations: user_server.go
[DEBUG] Found server method: myapp.user.UserService.GetUser in user_server.go
```

**If no indexing logs**: Files might be excluded or skipped.

**Solution**:
1. Re-index: `File > Invalidate Caches > Invalidate and Restart`
2. Check file isn't in `/gen/`, `/vendor/`, or test file
3. Verify Go plugin is enabled

### Issue 3: Files Found but Can't Convert to PsiElements

**Logs show:**
```
[INFO] Total targets found: 2 for myapp.user.UserService.GetUser
[WARN] Could not find file: /path/to/server.go
[WARN] Converted only 0 of 2 targets to PsiElements
[WARN] Failed to convert NavigationTargets to PsiElements
```

**Problem**: File paths in index are wrong or files moved

**Solution**:
1. Re-index: `File > Invalidate Caches`
2. Check file paths are absolute and correct
3. Files might have been moved since indexing

### Issue 4: Element Type Not Recognized

**Logs show:**
```
[DEBUG] GotoDeclaration triggered at offset 123, element: PsiWhiteSpace, text: ' '
[DEBUG] Parent element: null
[DEBUG] Could not determine qualified name for element
```

**Problem**: You clicked on whitespace or wrong element

**Solution**: Click **exactly** on the method name text, not before/after it.

### Issue 5: No Gutter Icons

**Check line marker logs**:
```bash
grep "Line marker for\|Created line marker" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
```

Should show:
```
[DEBUG] Line marker for method: myapp.user.UserService.GetUser
[DEBUG] Line marker targets for myapp.user.UserService.GetUser: 2 Go server, 0 Go client, 0 PHP
[INFO] Created line marker for myapp.user.UserService.GetUser with 2 targets
```

**If no line marker logs**: LineMarkerProvider not being called.

**Solution**:
- Make sure proto file is recognized as protobuf
- Check Protocol Buffers plugin is enabled
- Proto file might have syntax errors

## Quick Diagnostic Script

Run this to get all relevant logs:
```bash
LOG_FILE=~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log

echo "=== GotoDeclaration Events ==="
grep "GotoDeclaration triggered\|Searching for implementations" $LOG_FILE | tail -20

echo ""
echo "=== Index Queries ==="
grep "Found.*implementations\|Found.*client calls" $LOG_FILE | tail -20

echo ""
echo "=== Indexing Activity ==="
grep "Scanning Go file\|Found server method\|Indexing proto file" $LOG_FILE | tail -30

echo ""
echo "=== Conversion Issues ==="
grep "Could not find file\|Could not get PSI\|Failed to convert" $LOG_FILE | tail -20
```

## Test with Simple Example

Create minimal test files:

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

import "context"

type TestServiceServer struct{}

func (s *TestServiceServer) TestMethod(ctx context.Context, req *TestRequest) (*TestResponse, error) {
    return &TestResponse{}, nil
}
```

Steps:
1. Create these files in your project
2. Wait for indexing (status bar)
3. Check index logs:
   ```bash
   grep "test.TestService.TestMethod" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
   ```
4. Try Cmd+Click on `TestMethod` in proto file
5. Check navigation logs

## Expected Log Output for Working Navigation

Complete flow:
```
[DEBUG] Indexing proto file: test.proto
[DEBUG] Indexed 4 proto elements from test.proto
[DEBUG] Scanning Go file for server implementations: test_server.go  
[DEBUG] Found server method: test.TestService.TestMethod in test_server.go
[DEBUG] Indexed 1 server methods from test_server.go

... later when you Cmd+Click ...

[INFO] GotoDeclaration triggered at offset 89, element: PsiElement(IDENTIFIER), text: 'TestMethod'
[DEBUG] Parent element: PbServiceMethod
[DEBUG] Detected service method: test.TestService.TestMethod
[INFO] Searching for implementations of: test.TestService.TestMethod
[INFO] Found 1 Go server implementations for test.TestService.TestMethod
[INFO] Total targets found: 1 for test.TestService.TestMethod
[DEBUG] Converting 1 NavigationTargets to PsiElements
[DEBUG] Added navigation target: TestService.TestMethod (server implementation) at /path/test_server.go:6
[INFO] Successfully converted 1 targets to PsiElements
```

## Still Not Working?

Share these logs:
```bash
# Get last 100 lines with navapi entries
grep "ru.payday.navapi" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -100 > navapi-debug.log
```

Include:
1. Your proto file (sanitized)
2. Your Go server file (sanitized)
3. The `navapi-debug.log` output
4. Output from Index Diagnostics for nav-api indexes
