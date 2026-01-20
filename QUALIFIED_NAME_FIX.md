# Fixed: Qualified Name Mismatch

## Problem Discovered

Your logs showed the **exact issue**:

### What Was Indexed:
```
Found server method: GreeterService.SayHello in greeter.go
Found server method: GreeterService.SayGoodbye in greeter.go
```

### What Was Searched:
```
Searching for implementations of: test.api.GreeterService.SayGoodbye
Found 0 Go server implementations
```

### The Mismatch:
- **Index key**: `GreeterService.SayGoodbye` (NO package)
- **Search key**: `test.api.GreeterService.SayGoodbye` (WITH package)
- **Result**: No match! 0 found.

## Root Cause

**Proto Indexer**: Includes package prefix from `package test.api;`
- Creates keys like: `test.api.GreeterService.SayGoodbye`

**Go Indexer**: Only knows Go struct name, not proto package
- Creates keys like: `GreeterService.SayGoodbye`

**Search**: Uses proto's qualified name with package
- Searches for: `test.api.GreeterService.SayGoodbye`
- Doesn't match: `GreeterService.SayGoodbye`

## The Fix

Added **fallback search** without package prefix:

1. First search with full qualified name: `test.api.GreeterService.SayGoodbye`
2. If 0 results, extract last two parts: `GreeterService.SayGoodbye`
3. Search again with simple name
4. Combine all results

### Code Changes

**ProtoGotoDeclarationHandler.java**:
```java
// First try with full qualified name
List<NavigationTarget> goServerTargets = index.getValues(..., qualifiedName, ...);

// If no results and has package, try without package
if (goServerTargets.isEmpty() && qualifiedName.contains(".")) {
    String[] parts = qualifiedName.split("\\.");
    if (parts.length >= 2) {
        // Try ServiceName.MethodName only
        String simpleQualifiedName = parts[parts.length - 2] + "." + parts[parts.length - 1];
        List<NavigationTarget> fallbackTargets = index.getValues(..., simpleQualifiedName, ...);
        targets.addAll(fallbackTargets);
    }
}
```

**ProtoLineMarkerProvider.java**: Same fallback logic added.

## How It Works Now

### Example: `test.api.GreeterService.SayGoodbye`

1. **First search**: `test.api.GreeterService.SayGoodbye`
   - Result: 0 (no match in index)

2. **Extract simple name**: Last 2 parts
   - `test.api.GreeterService.SayGoodbye` → `GreeterService.SayGoodbye`

3. **Fallback search**: `GreeterService.SayGoodbye`
   - Result: Found! (matches indexed key)

4. **Navigation works!**

## New Log Output

After fix, you'll see:
```
Searching for implementations of: test.api.GreeterService.SayGoodbye
Found 0 Go server implementations for test.api.GreeterService.SayGoodbye
Retrying with simple name: GreeterService.SayGoodbye
Found 1 Go server implementations for GreeterService.SayGoodbye
Total targets found: 1 for test.api.GreeterService.SayGoodbye
```

## Installation

1. **Build**:
   ```bash
   ./gradlew buildPlugin --no-daemon --offline
   ```

2. **Install**: `build/distributions/nav-api-1.0-SNAPSHOT.zip`

3. **Restart**: No need to invalidate caches (code change only, not index)

4. **Test**: Cmd+Click on `SayGoodbye` in proto file

## Verification

After installing, check logs:
```bash
grep "Searching for implementations.*SayGoodbye" \
  ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log | tail -3
```

Should show:
```
Searching for implementations of: test.api.GreeterService.SayGoodbye
Retrying with simple name: GreeterService.SayGoodbye
Found 1 Go server implementations for GreeterService.SayGoodbye
```

## Why This Approach

### Alternative 1: Change Go Indexer (NOT CHOSEN)
We could make Go indexer try to guess proto package from:
- Go package name
- Import paths
- File structure

**Problems**:
- Complex and error-prone
- Go packages ≠ Proto packages
- Would need proto file lookup during indexing

### Alternative 2: Fallback Search (CHOSEN) ✅
- Simple and reliable
- Works for all cases
- No changes needed to indexing
- Handles package name variations

### Alternative 3: Multiple Index Keys (FUTURE)
Index each Go method with multiple keys:
- `GreeterService.SayGoodbye`
- `test.api.GreeterService.SayGoodbye` (if proto file found)

**Pros**: No fallback search needed
**Cons**: More complex indexing, requires proto lookup

## Edge Cases Handled

### Multi-level Packages
Proto: `package company.product.api;`
Search: `company.product.api.GreeterService.SayGoodbye`
Fallback: `GreeterService.SayGoodbye` ✅

### Single-level Packages
Proto: `package api;`
Search: `api.GreeterService.SayGoodbye`
Fallback: `GreeterService.SayGoodbye` ✅

### No Package
Proto: (no package statement)
Search: `GreeterService.SayGoodbye`
Fallback: Not needed (already matches) ✅

## Limitations

If you have **multiple services with same name** in different packages:
- `api.UserService.GetUser` → finds all `UserService.GetUser`
- `admin.UserService.GetUser` → finds all `UserService.GetUser`

Both would match the same indexed entries. This is acceptable because:
1. It's rare to have identically named services
2. Users can select the correct one from multiple results
3. Better to show extra results than no results

## Testing

Test with your greeter files:

```protobuf
// greeter.proto
package test.api;
service GreeterService {
  rpc SayGoodbye(GoodbyeRequest) returns (GoodbyeResponse);
}
```

```go
// greeter.go  
type GreeterServiceServer struct{}

func (s *GreeterServiceServer) SayGoodbye(...) {...}
```

1. Cmd+Click on `SayGoodbye` in proto
2. Should navigate to greeter.go
3. Check logs show fallback search succeeded

## Summary

**Before**: Exact key match required → Failed
**After**: Falls back to simple name → Succeeds

The fix is backward compatible and handles the common case where Go code doesn't know about proto package names.
