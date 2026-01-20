# Diagnosis: Why Your Greeter Navigation Doesn't Work

## Problem Found

Your proto searches for: `test.api.GreeterService.SayGoodbye`

But the index found: **0 implementations**

## Root Cause

Your files are located in:
```
/Users/r.akhmerov/IdeaProjects/nav-api/src/test/resources/test/
```

This directory is **NOT indexed** because:
1. It's under `src/test/` - test directory
2. It's under `resources/` - resource directory (not source code)
3. IntelliJ only indexes source roots by default

## Verification

Check what was indexed:
```bash
grep "Scanning Go file.*greeter\|Indexing proto file.*greeter" \
  ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
```

Result: **No matches** - files were never scanned!

Compare with other Go files:
```bash
grep "Scanning Go file for server" \
  ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | head -5
```

Shows: stdlib files like `server.go`, `h2_bundle.go` - from Go SDK, not your project!

## Solution Options

### Option 1: Move Files to Source Root (RECOMMENDED)

Move greeter files to a proper source directory:

```bash
# Create proper structure
mkdir -p api/test

# Move files
mv src/test/resources/test/greeter.proto api/test/
mv src/test/resources/test/greeter.go api/test/
```

Then in IntelliJ:
1. `File > Project Structure > Modules`
2. Mark `api/` as **Sources** (blue folder icon)
3. `File > Invalidate Caches > Invalidate and Restart`

### Option 2: Mark Test Resources as Source

In IntelliJ:
1. `File > Project Structure > Modules`
2. Find `src/test/resources/test` in the tree
3. Right-click → Mark as → **Sources** (or use toolbar button)
4. Apply
5. `File > Invalidate Caches > Invalidate and Restart`

After re-indexing, check logs:
```bash
grep "Scanning Go file.*greeter.go\|Found server method.*GreeterService" \
  ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -5
```

Should show:
```
Scanning Go file for server implementations: greeter.go
Found server method: test.api.GreeterService.SayHello in greeter.go
Found server method: test.api.GreeterService.SayGoodbye in greeter.go
```

### Option 3: Test with Real Project Files

If greeter is just a test, create real gRPC files in your actual project:

1. Create proto in project source root
2. Generate/write Go server implementation
3. Make sure files are in indexed directories:
   - ✅ `internal/`, `api/`, `pkg/`, `cmd/`
   - ❌ `vendor/`, `/gen/`, `/test/`, `/build/`

## Verify Fix

After applying solution, test:

1. **Check Index**:
   ```
   Help > Diagnostic Tools > Index Diagnostics
   ```
   Look for `ru.payday.navapi.go.server`
   Should show files and entries

2. **Check Logs**:
   ```bash
   grep "Found server method.*GreeterService" \
     ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
   ```
   Should show your greeter methods

3. **Try Navigation**:
   - Cmd+Click on `SayGoodbye` in proto
   - Should navigate to greeter.go

4. **Check Logs Again**:
   ```bash
   grep "Searching for implementations.*GreeterService.SayGoodbye" \
     ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -1
   ```
   Should show:
   ```
   Found 1 Go server implementations for test.api.GreeterService.SayGoodbye
   ```

## Why This Happened

IntelliJ's indexing philosophy:
- **Source roots** = indexed
- **Test source roots** = indexed (but for test scope only)
- **Resource directories** = NOT indexed (they're for data files, not code)
- **Test resources** = NOT indexed at all

Your file location: `src/test/resources/test/greeter.go`
- `src/test/` → test scope
- `resources/` → resource directory (not source)
- Result: **Not indexed**

## Project Structure Best Practices

For gRPC projects:

```
project/
├── api/                    # ✅ Proto definitions (mark as Sources)
│   └── service.proto
├── internal/               # ✅ Server implementations
│   └── server/
│       └── service_server.go
├── cmd/                    # ✅ Main packages
│   └── server/
│       └── main.go
├── pkg/                    # ✅ Shared packages
│   └── client/
│       └── client.go
├── gen/                    # ❌ Generated code (excluded)
│   └── pb/
├── vendor/                 # ❌ Dependencies (excluded)
└── test/                   # ⚠️ Test scope only
    └── integration/
```

Mark these as Sources:
- `api/` - proto files
- `internal/` - implementations
- `cmd/` - entry points
- `pkg/` - shared code

Mark these as Excluded:
- `gen/` - generated
- `vendor/` - dependencies
- `build/` - build output

## Quick Test Command

After moving files, check indexing worked:

```bash
# Clear old logs (optional)
# > ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log

# Trigger re-index in IDE
# File > Invalidate Caches > Invalidate and Restart

# After restart, check logs
tail -100 ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | \
  grep "GreeterService"
```

Should see:
```
Indexing proto file: greeter.proto
Indexed 6 proto elements from greeter.proto
Scanning Go file for server implementations: greeter.go
Found server method: test.api.GreeterService.SayHello in greeter.go
Found server method: test.api.GreeterService.SayGoodbye in greeter.go
Indexed 2 server methods from greeter.go
```

## Summary

**Current State**: Files in `src/test/resources/` → NOT indexed → 0 results

**Fix**: Move to source root → Indexed → Navigation works!

The plugin is working correctly - it just can't index files that aren't in IntelliJ's source scope.
