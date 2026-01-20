# Plugin Performance & Debugging Update

## Changes Made

### 1. Added Logging to All Indexes
All four index classes now include debug logging:
- `ProtoElementsIndex` - Logs when indexing proto files and how many elements found
- `GoServerImplementationsIndex` - Logs when finding server method implementations  
- `GoClientCallsIndex` - Ready for logging client calls
- `PhpClientCallsIndex` - Ready for logging PHP client calls

### 2. Optimized File Filters
All indexes now skip unnecessary directories to speed up indexing:

**Proto files** - Skip:
- `/node_modules/`
- `/vendor/`
- `/.git/`
- `/build/`
- `/dist/`

**Go files** - Skip:
- `*_test.go` files
- `/vendor/`
- `/.git/`
- `/build/`
- `/dist/`
- `/testdata/`

**PHP files** - Skip:
- `*Test.php` and `*.test.php` files
- `/vendor/`
- `/node_modules/`
- `/.git/`
- `/build/`
- `/dist/`
- `/tests/` and `/test/`

### 3. Incremented Index Versions
All index versions bumped from `1` to `2` to force re-indexing with new logic.

## How to Use

### Install Updated Plugin
1. Build: `./gradlew buildPlugin --no-daemon`
2. Install from: `build/distributions/nav-api-1.0-SNAPSHOT.zip`
3. Restart IntelliJ IDEA
4. **Important**: Go to `File > Invalidate Caches > Invalidate and Restart` to force re-indexing

### Enable Debug Logging
To see what the plugin is indexing:

1. Go to `Help > Diagnostic Tools > Debug Log Settings`
2. Add these lines:
   ```
   ru.payday.navapi.index:debug
   ```
3. Click OK
4. Logs will appear in `idea.log` (Help > Show Log in Finder/Explorer)

### Check Logs
After re-indexing, search `idea.log` for:
```
Indexing proto file: your_file.proto
Indexed 5 proto elements from your_file.proto
Found server method: MyService.MyMethod in server.go
```

## Performance Improvements

The optimized filters should significantly reduce indexing time by:
- Skipping test files (typically 30-50% of code files)
- Skipping vendor dependencies (can be thousands of files)
- Skipping build output directories

**Example**: If you have 10,000 Go files and 3,000 are tests and 5,000 are in vendor/, the plugin now only indexes ~2,000 files instead of 10,000.

## Troubleshooting Steps

### 1. Force Re-index
```
File > Invalidate Caches > Invalidate and Restart
```

### 2. Check Index Status
```
Help > Diagnostic Tools > Index Diagnostics
```
Look for:
- `ru.payday.navapi.proto.elements`
- `ru.payday.navapi.go.server`
- `ru.payday.navapi.go.client`
- `ru.payday.navapi.php.client`

### 3. Verify File Recognition
Make sure IntelliJ recognizes your files:
- `.proto` files should show protobuf icon
- `.go` files should show Go icon
- `.php` files should show PHP icon

If not, check that required plugins are enabled:
- `Settings > Plugins`
- Verify: Protocol Buffers, Go, PHP plugins are enabled

### 4. Test with Small Example
Create a minimal test case:

**test.proto**:
```protobuf
syntax = "proto3";
package test;

service TestService {
  rpc TestMethod(Request) returns (Response);
}

message Request {}
message Response {}
```

**test_server.go**:
```go
package main

type TestServiceServer struct{}

func (s *TestServiceServer) TestMethod(ctx context.Context, req *Request) (*Response, error) {
    return &Response{}, nil
}
```

After indexing completes:
1. Open `test.proto`
2. Look for gutter icon next to `TestMethod`
3. Click it - should navigate to `test_server.go`

### 5. Common Issues

**Issue**: "No gutter icons appear"
- **Fix**: Wait for indexing to complete (check status bar)
- **Fix**: Verify Go struct name ends with "Server": `TestServiceServer`
- **Fix**: Re-index: `File > Invalidate Caches`

**Issue**: "Navigation goes to wrong place"
- **Cause**: Multiple methods with same name
- **Check logs**: Look for "Found server method" entries
- **Solution**: Use unique service/method names

**Issue**: "Still slow after update"
- **Check**: Are files still being indexed from excluded dirs?
- **View logs**: Look for file paths containing `/vendor/`, `/test/`
- **If yes**: Mark those directories as "Excluded" in Project Structure

## Next Steps for Further Optimization

If indexing is still slow, consider:

### 1. Scope to Specific Directories
Modify `getInputFilter()` to only index specific paths:
```java
return file -> {
    String path = file.getPath();
    return file.getName().endsWith(".go") &&
           (path.contains("/internal/") || path.contains("/api/"));
};
```

### 2. Add Content-Based Filtering
Skip files that don't contain gRPC keywords:
```java
public DataIndexer<String, NavigationTarget, FileContent> getIndexer() {
    return fileContent -> {
        String content = fileContent.getContentAsText().toString();
        if (!content.contains("grpc") && !content.contains("Server")) {
            return Collections.emptyMap();
        }
        // ... rest of indexing logic
    };
}
```

### 3. Use Stub Indexes
For even better performance, consider using `StubIndexExtension` instead of `FileBasedIndexExtension` (more complex but faster).

## Monitoring Performance

Watch these metrics in `Index Diagnostics`:
- **Number of indexed files** - Should be much lower now
- **Indexing time per file** - Should be under 10ms for most files
- **Total index size** - Should be reasonable (< 100MB for large projects)

## References
- Debugging guide: `DEBUGGING_GUIDE.md`
- IntelliJ docs: https://plugins.jetbrains.com/docs/intellij/indexing-and-psi-stubs.html
