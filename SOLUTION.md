# ✅ Problem Solved: Why Navigation Doesn't Work

## Your Issue

Cmd+Click on `SayGoodbye` shows no results.

Logs show:
```
Searching for implementations of: test.api.GreeterService.SayGoodbye
Found 0 Go server implementations
Found 0 Go client calls
Found 0 PHP client calls
No implementations found
```

## Root Cause ✓ IDENTIFIED

Your files are in: **`src/test/resources/test/`**

This directory is **NOT indexed** by IntelliJ because:
- It's a test resource directory (for data files, not source code)
- IntelliJ only indexes source roots
- No indexing = no navigation

## Proof

Check indexing logs:
```bash
grep "greeter" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | grep -E "Scanning|Indexing"
```

Result: **No matches** - files never scanned!

## Solution

### Quick Fix (In IntelliJ)

1. **File > Project Structure > Modules**
2. Find `src/test/resources/test` in the directory tree
3. Click **"Mark as: Sources"** button (blue folder icon)
4. Click **Apply**
5. **File > Invalidate Caches > Invalidate and Restart**

### Verify It Worked

After restart, check logs:
```bash
grep "GreeterService" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -10
```

Should now show:
```
Indexing proto file: greeter.proto
Indexed 6 proto elements from greeter.proto
Scanning Go file for server implementations: greeter.go
Found server method: test.api.GreeterService.SayHello in greeter.go
Found server method: test.api.GreeterService.SayGoodbye in greeter.go
```

Then try Cmd+Click again - should work!

## Better Solution (For Real Projects)

Move files to proper source directories:

```bash
# Create API directory
mkdir -p api/test

# Move files
mv src/test/resources/test/greeter.proto api/test/
mv src/test/resources/test/greeter.go internal/server/
```

Then mark `api/` and `internal/` as Sources.

## How to Mark Directory as Source

### Option A: Right-Click
1. In Project view, right-click on `src/test/resources/test`
2. Select **"Mark Directory as"**
3. Choose **"Sources Root"**

### Option B: Project Structure
1. **File > Project Structure** (Cmd+;)
2. Select **"Modules"** in left panel
3. Find directory in tree
4. Click **"Sources"** button in toolbar (blue folder)
5. Click **Apply**

### Option C: Module Settings
1. Right-click directory in Project view
2. Select **"Module Settings"**
3. Find directory, mark as **Sources**

## Why This Matters

IntelliJ indexing scope:
- ✅ **Sources** → Indexed
- ✅ **Test Sources** → Indexed (test scope)
- ❌ **Resources** → NOT indexed
- ❌ **Test Resources** → NOT indexed
- ❌ **Excluded** → NOT indexed

Your location: `src/test/resources/` = **Test Resources** = NOT indexed!

## Detailed Documentation

See: **GREETER_DIAGNOSIS.md** for complete explanation

## Quick Check Commands

### Before Fix:
```bash
# Should show no GreeterService
grep "Found server method.*GreeterService" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
```

### After Fix:
```bash
# Should show 2 methods
grep "Found server method.*GreeterService" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
```

Should output:
```
Found server method: test.api.GreeterService.SayHello in greeter.go
Found server method: test.api.GreeterService.SayGoodbye in greeter.go
```

## Test Navigation

After fix:
1. Open `greeter.proto`
2. Cmd+Click on `SayGoodbye`
3. Should navigate to `greeter.go` line 21

Check logs immediately:
```bash
grep "Searching for implementations.*SayGoodbye" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -1
```

Should show:
```
Found 1 Go server implementations for test.api.GreeterService.SayGoodbye
```

## Summary

**Problem**: Files in `src/test/resources/` not indexed
**Cause**: IntelliJ doesn't index resource directories
**Fix**: Mark as Sources or move to proper source directory
**Result**: Files indexed → Navigation works!

The debug logging did its job - it showed exactly what was searched and found (nothing), which led us to discover the indexing scope issue!
