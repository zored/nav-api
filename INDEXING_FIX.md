# Critical Fix: Indexing Error Resolved

## Problem Fixed

**Error**: `java.lang.Throwable: Indexing process should not rely on non-indexed file data.`

This is a **critical violation** of IntelliJ's indexing rules that would cause:
- Errors in logs
- Potential indexing failures
- IDE instability

## Root Cause

In `GoClientCallsIndex.java`, the code was calling:
```java
PsiElement resolved = ref.resolve();  // ❌ FORBIDDEN during indexing!
GoType type = varDef.getGoType(null); // ❌ FORBIDDEN during indexing!
```

These operations trigger queries to other indexes and PSI resolution, which **must not** happen during the indexing phase.

## The Fix

Replaced resolution-based logic with **pure syntactic analysis**:

### Before (BROKEN):
```java
private String inferServiceNameFromContext(PsiElement element) {
    if (element instanceof GoReferenceExpression) {
        GoReferenceExpression ref = (GoReferenceExpression) element;
        PsiElement resolved = ref.resolve();  // ❌ Triggers other index queries
        if (resolved instanceof GoVarDefinition) {
            GoVarDefinition varDef = (GoVarDefinition) resolved;
            GoType type = varDef.getGoType(null);  // ❌ Triggers type resolution
            // ...
        }
    }
}
```

### After (FIXED):
```java
private String inferServiceNameFromContext(PsiElement element) {
    // Only use text-based analysis - no resolve() calls!
    if (element instanceof GoReferenceExpression) {
        GoReferenceExpression ref = (GoReferenceExpression) element;
        String text = ref.getText();  // ✅ Safe: only reads text
        
        // Extract from patterns: userClient -> User
        if (text.toLowerCase().endsWith("client")) {
            String baseName = text.substring(0, text.length() - "client".length());
            return Character.toUpperCase(baseName.charAt(0)) + baseName.substring(1);
        }
    }
}
```

## Additional Improvements

### 1. Added `/gen/` and `/generated/` Filters

All indexes now skip generated code directories:
- `/gen/`
- `/generated/`

This prevents indexing auto-generated gRPC code (which can be large and slow to parse).

### 2. Updated Index Versions

All indexes incremented to version `3` to force re-indexing with fixed logic.

## Impact

### What This Fixes:
✅ No more "Indexing process should not rely on non-indexed file data" errors  
✅ Faster indexing (skips generated files)  
✅ More stable IDE behavior  
✅ No more potential deadlocks during indexing  

### Trade-off:
The client call detection is now heuristic-based instead of type-based:
- Works for: `userClient.GetUser()`, `orderServiceClient.CreateOrder()`
- Won't work as well for: `c.GetUser()` (too generic variable name)

This is **acceptable** because:
1. It's safer and follows IntelliJ best practices
2. Most Go code uses descriptive variable names
3. The alternative (using resolve()) is **forbidden** and breaks the IDE

## How to Test

### 1. Install Fixed Plugin
```bash
./gradlew buildPlugin --no-daemon
```
Install from `build/distributions/nav-api-1.0-SNAPSHOT.zip`

### 2. Force Re-index
```
File > Invalidate Caches > Invalidate and Restart
```

### 3. Check Logs
After re-indexing, the error should **NOT** appear:
```bash
grep "Indexing process should not rely" ~/Library/Logs/JetBrains/IntelliJIdea2025.3/idea.log
```

Should return nothing (or old errors before the fix).

### 4. Verify Client Call Detection

Create a test file:
```go
package main

func main() {
    userClient := NewUserServiceClient(conn)
    resp, err := userClient.GetUser(ctx, req)  // Should be indexed
}
```

Check logs for:
```
Found client call: User.GetUser
```

## IntelliJ Indexing Rules (Reference)

For future development, remember these rules:

### ✅ ALLOWED during indexing:
- Reading file text: `fileContent.getContentAsText()`
- Traversing PSI tree: `PsiTreeUtil.findChildrenOfType()`
- Getting text: `element.getText()`
- String manipulation
- Pattern matching on text

### ❌ FORBIDDEN during indexing:
- Resolving references: `reference.resolve()`
- Querying other indexes: `FileBasedIndex.getInstance().getValues()`
- Type resolution: `element.getGoType()`
- Searching by stubs: `StubIndex.getElements()`
- Accessing project model
- Any operation that depends on other files being indexed

### Why These Rules Exist:
- **Avoid circular dependencies**: Index A can't query Index B which queries Index A
- **Prevent deadlocks**: Files are indexed in parallel
- **Ensure consistency**: Can't rely on partially-indexed data
- **Performance**: Resolution is expensive

## Files Changed

1. `ProtoElementsIndex.java` - Added `/gen/` filter, version → 3
2. `GoServerImplementationsIndex.java` - Added `/gen/` filter, version → 3  
3. `GoClientCallsIndex.java` - **Fixed resolve() issue**, added `/gen/` filter, version → 3
4. `PhpClientCallsIndex.java` - Added `/gen/` filter, version → 3

## Next Steps

If you need more sophisticated client call detection:
1. Use a different approach (line markers, inspections, or goto handlers)
2. These run **after** indexing completes, so resolve() is safe
3. Trade-off: slower navigation vs. more accurate detection

Current approach prioritizes:
- ✅ Correctness (no IDE crashes)
- ✅ Performance (fast indexing)
- ⚠️  Coverage (good but not perfect client call detection)
